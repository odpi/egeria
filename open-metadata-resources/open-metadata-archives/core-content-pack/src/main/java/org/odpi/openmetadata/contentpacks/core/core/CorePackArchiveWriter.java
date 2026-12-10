/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.contentpacks.core.core;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.adapters.connectors.EgeriaRoleDefinition;
import org.odpi.openmetadata.adapters.connectors.ExceptionTypeDefinition;
import org.odpi.openmetadata.adapters.connectors.controls.*;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.DaysOfWeekGuard;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.WriteAuditLogRequestParameter;
import org.odpi.openmetadata.adapters.connectors.jacquard.productcatalog.ProductPerspectiveDefinition;
import org.odpi.openmetadata.contentpacks.core.*;
import org.odpi.openmetadata.contentpacks.core.base.ContentPackBaseArchiveWriter;
import org.odpi.openmetadata.frameworks.connectors.ConnectorProvider;
import org.odpi.openmetadata.frameworks.integration.bitol.common.BitolAuthoritativeDefinitionType;
import org.odpi.openmetadata.frameworks.integration.bitol.common.BitolDocument;
import org.odpi.openmetadata.frameworks.integration.bitol.common.BitolSupportScope;
import org.odpi.openmetadata.frameworks.integration.bitol.common.BitolSupportTool;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractComparisonOperator;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractQualityDimension;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractQualityMetric;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractQualitySeverity;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractQualityType;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractSLADriver;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractSemanticType;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractServerType;
import org.odpi.openmetadata.frameworks.integration.bitol.odps.DataProductManagementPortContent;
import org.odpi.openmetadata.frameworks.integration.bitol.odps.DataProductManagementPortType;
import org.odpi.openmetadata.frameworks.integration.bitol.odps.DataProductType;
import org.odpi.openmetadata.frameworks.connectors.properties.users.AccessOperation;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.enums.*;
import org.odpi.openmetadata.frameworks.openmetadata.mapper.OpenMetadataValidValues;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.*;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.DataType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyDatabaseAnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyResourceManagerAnnotationType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;

import java.util.*;

import static org.odpi.openmetadata.frameworks.openmetadata.mapper.OpenMetadataValidValues.constructValidValueQualifiedName;

/**
 * CorePackArchiveWriter creates an open metadata archive that includes the connector type
 * information for the default open connectors supplied by the egeria project.
 */
public class CorePackArchiveWriter extends ContentPackBaseArchiveWriter
{
    /**
     * The default constructor initializes the archive.
     */
    public CorePackArchiveWriter()
    {
        super(ContentPackDefinition.CORE_CONTENT_PACK.getArchiveGUID(),
              ContentPackDefinition.CORE_CONTENT_PACK.getArchiveName(),
              ContentPackDefinition.CORE_CONTENT_PACK.getArchiveDescription(),
              ContentPackDefinition.CORE_CONTENT_PACK.getArchiveFileName(),
              null);
    }


    /**
     * Implemented by subclass to add the content.
     */
    @Override
    public void getArchiveContent()
    {
        /*
         * Add the content collections
         */
        addContentCollections(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Add the root digital product catalog.
         */
        addDigitalProductCatalogDefinition(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Write exception types used by Egeria's connectors.
         */
        writeExceptionTypes();

        /*
         * Write the certification types for standards that organizations commonly work towards.
         */
        writeCertificationTypes();

        /*
         * Write the six STRIDE threats that threat models link their risks to.
         */
        writeStrideThreats();

        /*
         * Add the perspectives for the digital product catalogs.
         */
        for (ProductPerspectiveDefinition perspectiveDefinition : ProductPerspectiveDefinition.values())
        {
            this.addPerspective(perspectiveDefinition.getGUID(),
                                perspectiveDefinition.getQualifiedName(),
                                perspectiveDefinition.getDisplayName(),
                                perspectiveDefinition.getIdentifier(),
                                perspectiveDefinition.getDescription(),
                                perspectiveDefinition.getURL());
        }

        /*
         * Add valid metadata values for the Survey Action Framework standard controls.
         */
        for (AnalysisStep analysisStep : AnalysisStep.values())
        {
            this.addAnalysisStep(analysisStep.getName(), analysisStep.getDescription());
        }

        for (SurveyResourceManagerAnnotationType annotationType : SurveyResourceManagerAnnotationType.values())
        {
            this.addAnnotationType(annotationType);
        }

        for (SurveyDatabaseAnnotationType annotationType : SurveyDatabaseAnnotationType.values())
        {
            this.addAnnotationType(annotationType);
        }

        /*
         * Add the valid metadata values used in the resourceUse property of the ResourceList relationship.
         */
        for (ResourceUse resourceUse : ResourceUse.values())
        {
            Map<String, String> additionalProperties = null;

            if (resourceUse.getResourceUseProperties() != null)
            {
                additionalProperties = new HashMap<>();

                for (ResourceUseProperties resourceUseProperties : resourceUse.getResourceUseProperties())
                {
                    additionalProperties.put(resourceUseProperties.getName(), resourceUseProperties.getDescription());
                }
            }

            this.addValidMetadataValue(null,
                                       resourceUse.getResourceUse(),
                                       resourceUse.getDescription(),
                                       OpenMetadataProperty.RESOURCE_USE.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       resourceUse.getResourceUse(),
                                       resourceUse.ordinal(),
                                       false,
                                       true,
                                       additionalProperties);
        }


        /*
         * Add the valid metadata values used in the standard zone name.
         */
        for (GovernanceZoneName governanceZoneName : GovernanceZoneName.values())
        {
            this.addValidMetadataValue(governanceZoneName.getDisplayName(),
                                       governanceZoneName.getDescription(),
                                       OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                       null,
                                       null,
                                       governanceZoneName.getZoneName());
        }


        /*
         * Add the valid metadata values used in the scope property found in many elements.
         */
        for (ScopeDefinition scopeDefinition : ScopeDefinition.values())
        {
            this.addValidMetadataValue(scopeDefinition.getPreferredValue(),
                                       scopeDefinition.getDescription(),
                                       OpenMetadataProperty.SCOPE.name,
                                       null,
                                       null,
                                       scopeDefinition.getPreferredValue());
        }

        /*
         * Add the valid metadata values used in the solutionComponentType property of the SolutionComponent entity.
         */
        for (SolutionComponentType solutionComponentType : SolutionComponentType.values())
        {
            this.addValidMetadataValue(solutionComponentType.getSolutionComponentType(),
                                       solutionComponentType.getDescription(),
                                       OpenMetadataProperty.SOLUTION_COMPONENT_TYPE.name,
                                       null,
                                       null,
                                       solutionComponentType.getSolutionComponentType());
        }


        /*
         * The resource use properties provide the mapNames for resource use properties.
         * There are no values for these map names.
         */
        for (ResourceUseProperties resourceUseProperties : ResourceUseProperties.values())
        {
            this.addValidMetadataValue(resourceUseProperties.getName(),
                                       resourceUseProperties.getDescription(),
                                       OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                       OpenMetadataType.RESOURCE_LIST_RELATIONSHIP.typeName,
                                       null,
                                       resourceUseProperties.getName());
        }

        /*
         * Add the valid metadata values used in the projectPhase property of the Project entity.
         */
        for (ProjectPhase projectPhase : ProjectPhase.values())
        {
            this.addValidMetadataValue(projectPhase.getName(),
                                       projectPhase.getDescription(),
                                       OpenMetadataProperty.PROJECT_PHASE.name,
                                       null,
                                       null,
                                       projectPhase.getName());
        }


        /*
         * Add the valid metadata values used in the projectPhase property of the Project entity.
         */
        for (ActionType actionType : ActionType.values())
        {
            this.addValidMetadataValue(actionType.getDisplayName(),
                                       actionType.getDescription(),
                                       OpenMetadataProperty.CATEGORY.name,
                                       OpenMetadataType.ACTION.typeName,
                                       null,
                                       actionType.getDisplayName());
        }

        /*
         * Add the valid metadata values used in the parameterType property of the APIParameter schema attribute.
         */
        for (APIParameterType apiParameterType : APIParameterType.values())
        {
            this.addValidMetadataValue(apiParameterType.getDisplayName(),
                                       apiParameterType.getDescription(),
                                       OpenMetadataProperty.PARAMETER_TYPE.name,
                                       OpenMetadataType.API_PARAMETER.typeName,
                                       null,
                                       apiParameterType.getDisplayName());
        }

        /*
         * Add the valid metadata values used in the compositionRelationshipType property of the LinkedExternalSchemaType relationship.
         */
        for (CompositionRelationshipType compositionRelationshipType : CompositionRelationshipType.values())
        {
            this.addValidMetadataValue(compositionRelationshipType.getDisplayName(),
                                       compositionRelationshipType.getDescription(),
                                       OpenMetadataProperty.COMPOSITION_RELATIONSHIP_TYPE.name,
                                       OpenMetadataType.LINKED_EXTERNAL_SCHEMA_TYPE_RELATIONSHIP.typeName,
                                       null,
                                       compositionRelationshipType.getDisplayName());
        }

        for (ConfidenceLevel confidenceLevel : ConfidenceLevel.values())
        {
            this.addValidMetadataValue(confidenceLevel.getDisplayName(),
                                       confidenceLevel.getDescription(),
                                       OpenMetadataProperty.CONFIDENCE_LEVEL.name,
                                       DataType.INT.getDisplayName(),
                                       OpenMetadataType.CONFIDENCE_CLASSIFICATION.typeName,
                                       null,
                                       Integer.toString(confidenceLevel.getOrdinal()),
                                       confidenceLevel.getOrdinal());
        }

        for (ConfidentialityLevel confidentialityLevel : ConfidentialityLevel.values())
        {
            this.addValidMetadataValue(confidentialityLevel.getDisplayName(),
                                       confidentialityLevel.getDescription(),
                                       OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name,
                                       DataType.INT.getDisplayName(),
                                       OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                       null,
                                       Integer.toString(confidentialityLevel.getOrdinal()),
                                       confidentialityLevel.getOrdinal());
        }

        for (CriticalityLevel criticalityLevel : CriticalityLevel.values())
        {
            this.addValidMetadataValue(criticalityLevel.getDisplayName(),
                                       criticalityLevel.getDescription(),
                                       OpenMetadataProperty.CRITICALITY_LEVEL.name,
                                       DataType.INT.getDisplayName(),
                                       OpenMetadataType.CRITICALITY_CLASSIFICATION.typeName,
                                       null,
                                       Integer.toString(criticalityLevel.getOrdinal()),
                                       criticalityLevel.getOrdinal());
        }

        for (GovernanceDomain governanceDomain : GovernanceDomain.values())
        {
            this.addValidMetadataValue(governanceDomain.getDisplayName(),
                                       governanceDomain.getDescription(),
                                       OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                       DataType.INT.getDisplayName(),
                                       null,
                                       null,
                                       Integer.toString(governanceDomain.getOrdinal()),
                                       governanceDomain.getOrdinal());
        }

        for (RetentionBasis retentionBasis : RetentionBasis.values())
        {
            this.addValidMetadataValue(retentionBasis.getDisplayName(),
                                       retentionBasis.getDescription(),
                                       OpenMetadataProperty.RETENTION_BASIS.name,
                                       DataType.INT.getDisplayName(),
                                       OpenMetadataType.RETENTION_CLASSIFICATION.typeName,
                                       null,
                                       Integer.toString(retentionBasis.getOrdinal()),
                                       retentionBasis.getOrdinal());
        }

        for (StatusIdentifier statusIdentifier : StatusIdentifier.values())
        {
            this.addValidMetadataValue(statusIdentifier.getDisplayName(),
                                       statusIdentifier.getDescription(),
                                       OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                       DataType.INT.getDisplayName(),
                                       null,
                                       null,
                                       Integer.toString(statusIdentifier.ordinal()),
                                       statusIdentifier.ordinal());
        }

        for (SeverityLevel severityLevel : SeverityLevel.values())
        {
            this.addValidMetadataValue(severityLevel.getDisplayName(),
                                       severityLevel.getDescription(),
                                       OpenMetadataProperty.SEVERITY_LEVEL.name,
                                       DataType.INT.getDisplayName(),
                                       null,
                                       null,
                                       Integer.toString(severityLevel.ordinal()),
                                       severityLevel.ordinal());
        }

        /*
         * Add the valid metadata values used in the projectHealth property of the Project entity.
         */
        for (ProjectHealth projectHealth : ProjectHealth.values())
        {
            Map<String, String> additionalProperties = new HashMap<>();

            additionalProperties.put("colour", projectHealth.getColour());

            this.addValidMetadataValue(null,
                                       projectHealth.getName(),
                                       projectHealth.getDescription(),
                                       OpenMetadataProperty.PROJECT_HEALTH.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       projectHealth.getName(),
                                       projectHealth.ordinal(),
                                       false,
                                       true,
                                       additionalProperties);
        }


        /*
         * Add the valid metadata values used in the projectStatus property of the Project entity.
         */
        for (ProjectStatus projectStatus : ProjectStatus.values())
        {
            this.addValidMetadataValue(projectStatus.getName(),
                                       projectStatus.getDescription(),
                                       OpenMetadataProperty.PROJECT_STATUS.name,
                                       null,
                                       null,
                                       projectStatus.getName());
        }


        /*
         * Add the valid metadata values used in the category property of the Referenceable entity.
         */
        for (Category category : Category.values())
        {
            this.addValidMetadataValue(category.getName(),
                                       category.getDescription(),
                                       OpenMetadataProperty.CATEGORY.name,
                                       null,
                                       null,
                                       category.getName());
        }

        /*
         * Add the valid metadata values used in the actorRoleGroups list in  the PersonRole entity.
         */
        for (ActorRoleGroup actorRoleGroup : ActorRoleGroup.values())
        {
            this.addValidMetadataValue(actorRoleGroup.getGUID(),
                                       actorRoleGroup.getName(),
                                       actorRoleGroup.getDescription(),
                                       OpenMetadataProperty.ACTOR_ROLE_GROUPS.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       actorRoleGroup.getName(),
                                       0,
                                       false,
                                       true,
                                       null);
        }


        /*
         * Add the valid metadata values used in the relevanceClass property of the ContentRelevance classification.
         */
        for (ContentRelevanceClass contentRelevanceClass : ContentRelevanceClass.values())
        {
            this.addValidMetadataValue(contentRelevanceClass.getGUID(),
                                       contentRelevanceClass.getName(),
                                       contentRelevanceClass.getDescription(),
                                       OpenMetadataProperty.RELEVANCE_CLASS.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       contentRelevanceClass.getName(),
                                       0,
                                       false,
                                       true,
                                       null);
        }


        /*
         * Add the valid metadata values used in the measurementState property of an annotation.
         */
        for (MeasurementState measurementState : MeasurementState.values())
        {
            this.addValidMetadataValue(measurementState.getGUID(),
                                       measurementState.getName(),
                                       measurementState.getDescription(),
                                       OpenMetadataProperty.MEASUREMENT_STATE.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       measurementState.getName(),
                                       0,
                                       false,
                                       true,
                                       null);
        }


        /*
         * Add the vocabularies of the Bitol data contract and data product standards.
         */
        addBitolValidValues();


        /*
         * Add valid metadata values for open metadata types that have been reformatted.
         * The GUIDs are saved in a look-up map
         * to make it easy to link other elements to these valid values later.
         */
        for (OpenMetadataType openMetadataType : OpenMetadataType.values())
        {
            this.addOpenMetadataType(openMetadataType);
        }

        for (OpenMetadataProperty openMetadataProperty : OpenMetadataProperty.values())
        {
            /*
             * A property whose constant ends in _DEPRECATED is kept only so that the type archives can still
             * declare an attribute that existing repositories hold.  It is not offered as a valid property name.
             */
            if (! openMetadataProperty.name().endsWith("_DEPRECATED"))
            {
                this.addOpenMetadataProperty(openMetadataProperty);
            }
        }

        /*===========================================
         * Add the open metadata enums for element headers
         */
        for (ElementStatus elementStatus : ElementStatus.values())
        {
            this.addValidMetadataValue(elementStatus.getDisplayName(),
                                       elementStatus.getDescription(),
                                       OpenMetadataProperty.STATUS.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       elementStatus.name(),
                                       elementStatus.ordinal());
        }

        for (ElementOriginCategory originCategory : ElementOriginCategory.values())
        {
            this.addValidMetadataValue(originCategory.getDisplayName(),
                                       originCategory.getDescription(),
                                       OpenMetadataProperty.ORIGIN_CATEGORY.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       originCategory.name(),
                                       originCategory.ordinal());
        }

        /*===========================================
         * Add the open metadata API enums
         */

        for (SequencingOrder sequencingOrder : SequencingOrder.values())
        {
            this.addValidMetadataValue(sequencingOrder.getDisplayName(),
                                       sequencingOrder.getDescription(),
                                       OpenMetadataProperty.SEQUENCING_ORDER.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       sequencingOrder.name(),
                                       sequencingOrder.ordinal());
        }

        for (PropertyComparisonOperator operator : PropertyComparisonOperator.values())
        {
            this.addValidMetadataValue(operator.getDisplayName(),
                                       operator.getDescription(),
                                       OpenMetadataProperty.PROPERTY_COMPARISON_OPERATOR.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       operator.name(),
                                       operator.ordinal());
        }

        for (MatchCriteria matchCriteria : MatchCriteria.values())
        {
            this.addValidMetadataValue(matchCriteria.getDisplayName(),
                                       matchCriteria.getDescription(),
                                       OpenMetadataProperty.MATCH_CRITERIA.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       matchCriteria.name(),
                                       matchCriteria.ordinal());
        }

        for (EndMatchCriteria endMatchCriteria : EndMatchCriteria.values())
        {
            this.addValidMetadataValue(endMatchCriteria.getDisplayName(),
                                       endMatchCriteria.getDescription(),
                                       OpenMetadataProperty.END_MATCH_CRITERIA.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       endMatchCriteria.name(),
                                       endMatchCriteria.ordinal());
        }


        for (PrimitiveTypeCategory primitiveTypeCategory : PrimitiveTypeCategory.values())
        {
            this.addValidMetadataValue(primitiveTypeCategory.getDisplayName(),
                                       primitiveTypeCategory.getDescription(),
                                       OpenMetadataProperty.PRIMITIVE_TYPE_CATEGORY.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       primitiveTypeCategory.name(),
                                       primitiveTypeCategory.ordinal());
        }

        /*===========================================
         * Add the open connector framework user account/secret store enums
         */

        for (AccessOperation accessOperation : AccessOperation.values())
        {
            this.addValidMetadataValue(accessOperation.getName(),
                                       accessOperation.getDescription(),
                                       OpenMetadataProperty.OPERATION_NAME.name,
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       accessOperation.name(),
                                       accessOperation.ordinal());
        }

        for (UserAccountStatus userAccountStatus : UserAccountStatus.values())
        {
            this.addValidMetadataValue(userAccountStatus.getName(),
                                       userAccountStatus.getDescription(),
                                       "userAccountStatus",
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       userAccountStatus.name(),
                                       userAccountStatus.ordinal());
        }

        for (UserAccountType userAccountType : UserAccountType.values())
        {
            this.addValidMetadataValue(userAccountType.getName(),
                                       userAccountType.getDescription(),
                                       "userAccountType",
                                       DataType.STRING.getDisplayName(),
                                       null,
                                       null,
                                       userAccountType.name(),
                                       userAccountType.ordinal());
        }

        /*===========================================
         * Add the report spec enums
         */

        /*===========================================
         * Add the open metadata type enums
         */

        addOpenMetadataEnumValidNames(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                      ActivityStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ActivityStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.ACTIVITY_TYPE.name,
                                      ActivityType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ActivityType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.ANNOTATION_STATUS.name,
                                      AnnotationStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(AnnotationStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.BUSINESS_CAPABILITY_TYPE.name,
                                      BusinessCapabilityType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(BusinessCapabilityType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.IMPLEMENTATION_STATUS.name,
                                      ControlImplementationStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ControlImplementationStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.BYTE_ORDERING.name,
                                      ByteOrdering.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ByteOrdering.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.USE_TYPE.name,
                                      CapabilityAssetUseType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(CapabilityAssetUseType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.MEMBERSHIP_STATUS.name,
                                      CollectionMemberStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(CollectionMemberStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.COMMENT_TYPE.name,
                                      CommentType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(CommentType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.CONTACT_METHOD_TYPE.name,
                                      ContactMethodType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ContactMethodType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.CONTENT_STATUS.name,
                                      ContentStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ContentStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.COVERAGE_CATEGORY.name,
                                      CoverageCategory.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(CoverageCategory.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.SEAL_STATUS.name,
                                      SealStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(SealStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.ROLE_TYPE.name,
                                      CrowdSourcingRole.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(CrowdSourcingRole.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.ASSIGNMENT_STATUS.name,
                                      DataValueAssignmentStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(DataValueAssignmentStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.SORT_ORDER.name,
                                      DataItemSortOrder.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(DataItemSortOrder.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.DELETE_METHOD.name,
                                      DeleteMethod.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(DeleteMethod.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.DEPLOYMENT_STATUS.name,
                                      DeploymentStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(DeploymentStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.INCIDENT_STATUS.name,
                                      IncidentReportStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(IncidentReportStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.KEY_PATTERN.name,
                                      KeyPattern.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(KeyPattern.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.MEDIA_TYPE.name,
                                      MediaType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(MediaType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.DEFAULT_MEDIA_USAGE.name,
                                      MediaUsage.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(MediaUsage.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.MEDIA_USAGE.name,
                                      MediaUsage.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(MediaUsage.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.PERMITTED_SYNCHRONIZATION.name,
                                      PermittedSynchronization.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(PermittedSynchronization.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.PORT_TYPE.name,
                                      PortType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(PortType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.CONTAINMENT_TYPE.name,
                                      ProcessContainmentType.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(ProcessContainmentType.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.DECORATION.name,
                                      RelationshipDecoration.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(RelationshipDecoration.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.DIRECTION.name,
                                      SolutionPortDirection.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(SolutionPortDirection.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.STARS.name,
                                      StarRating.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(StarRating.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.TERM_ASSIGNMENT_STATUS.name,
                                      TermAssignmentStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(TermAssignmentStatus.values())));

        addOpenMetadataEnumValidNames(OpenMetadataProperty.TERM_RELATIONSHIP_STATUS.name,
                                      TermRelationshipStatus.getOpenTypeName(),
                                      new ArrayList<>(Arrays.asList(TermRelationshipStatus.values())));

        /*
         * Add the valid metadata values for dataType.
         */
        for (DataType dataType : DataType.values())
        {
            this.addDataType(dataType);
        }


        /*
         * Add valid metadata values for deployedImplementationType.  The GUIDs are saved in a look-up map
         * to make it easy to link other elements to these valid values later.
         */
        for (DeployedImplementationType deployedImplementationType : DeployedImplementationType.values())
        {
            this.addDeployedImplementationType(deployedImplementationType);
        }

        /*
         * Technology types for resources from many technologies that are identified by their resource name within
         * a namespace (for example by OpenLineage).
         */
        List<DeployedImplementationTypeDefinition> resourceTechnologyTypes = new ArrayList<>();

        resourceTechnologyTypes.addAll(Arrays.asList(DataWarehouseDeployedImplementationType.values()));
        resourceTechnologyTypes.addAll(Arrays.asList(NoSQLDeployedImplementationType.values()));
        resourceTechnologyTypes.addAll(Arrays.asList(FileStoreDeployedImplementationType.values()));
        resourceTechnologyTypes.addAll(Arrays.asList(DocumentManagementDeployedImplementationType.values()));
        resourceTechnologyTypes.addAll(Arrays.asList(EventStreamDeployedImplementationType.values()));
        resourceTechnologyTypes.addAll(Arrays.asList(DataPipelineDeployedImplementationType.values()));

        for (DeployedImplementationTypeDefinition deployedImplementationType : resourceTechnologyTypes)
        {
            this.addDeployedImplementationType(deployedImplementationType);
        }


        /*
         * Add the valid values for the assignmentType property.
         */
        for (AssignmentType assignmentType : AssignmentType.values())
        {
            this.addAssignmentType(assignmentType.getDisplayName(),
                                   assignmentType.getDescription(),
                                   assignmentType.getDescriptionGUID());
        }


        /*
         * Add the list of property types used in specifications.
         */
        for (SpecificationPropertyType specificationPropertyType : SpecificationPropertyType.values())
        {
            this.addAttributeName(specificationPropertyType.getPropertyType(),
                                  specificationPropertyType.getDescription());
        }

        /*
         * Add the connector type definitions for the connectors supplied by Egeria.
         */
        for (EgeriaOpenConnectorDefinition egeriaOpenConnectorDefinition : EgeriaOpenConnectorDefinition.values())
        {
            if (egeriaOpenConnectorDefinition.getConnectorProviderClassName() != null)
            {
                try
                {
                    Class<?> connectorProviderClass = Class.forName(egeriaOpenConnectorDefinition.getConnectorProviderClassName());
                    Object   potentialConnectorProvider = connectorProviderClass.getDeclaredConstructor().newInstance();

                    ConnectorProvider connectorProvider = (ConnectorProvider)potentialConnectorProvider;
                    String connectorTypeGUID = archiveHelper.addConnectorType(connectorProvider);

                    archiveHelper.addMemberToCollection(ContentCollectionDefinition.OPEN_CONNECTORS.getGUID(), connectorTypeGUID, null);
                }
                catch (Exception error)
                {
                    System.err.println("Connector Provider Exception: " + error);
                    System.exit(-1);
                }
            }
        }

        /*
         * Add catalog templates
         */
        this.addEndpointCatalogTemplates();
        this.addSoftwareServerCatalogTemplates(ContentPackDefinition.CORE_CONTENT_PACK);
        this.addDataAssetCatalogTemplates(ContentPackDefinition.CORE_CONTENT_PACK);
        this.addDataSetCatalogTemplates(ContentPackDefinition.CORE_CONTENT_PACK);
        this.addTabularDataSetCatalogTemplates(ContentPackDefinition.CORE_CONTENT_PACK);
        this.addResourceCatalogTemplates(ContentPackDefinition.CORE_CONTENT_PACK);

        this.addMacBookProCatalogTemplate();
        this.addFileSystemTemplate();
        this.addUNIXFileSystemTemplate();

        /*
         * Add valid metadata values for deployedImplementationType.  The GUIDs are saved in a look-up map
         * to make it easy to link other elements to these valid values later.
         */
        for (EgeriaDeployedImplementationType deployedImplementationType : EgeriaDeployedImplementationType.values())
        {
            this.addDeployedImplementationType(deployedImplementationType);
        }

        /*
         * Add information supply chains.
         */
        super.addInformationSupplyChains();
        this.addSampleInformationSupplyChain();

        /*
         * Add Egeria's common solution definitions
         */
        archiveHelper.addSolutionRoles(List.of(EgeriaRoleDefinition.values()));
        archiveHelper.addSolutionComponents(List.of(org.odpi.openmetadata.adapters.connectors.EgeriaSolutionComponent.values()));
        archiveHelper.addSolutionComponentActors(List.of(org.odpi.openmetadata.adapters.connectors.EgeriaSolutionComponentActor.values()));
        archiveHelper.addSolutionComponentWires(List.of(org.odpi.openmetadata.adapters.connectors.EgeriaSolutionComponentWire.values()));
        archiveHelper.addSolutionBlueprints(List.of(org.odpi.openmetadata.adapters.connectors.EgeriaSolutionBlueprint.values()), ContentCollectionDefinition.EGERIA_SOLUTIONS.getGUID());


        /*
         * Create the default integration group.
         */
        super.addIntegrationGroups(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Add the integration connectors to the default integration group
         */
        super.addIntegrationConnectors(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Create the default governance engines
         */
        super.createGovernanceEngines(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Register the governance services that are going to be in the default governance engines.
         */
        super.createGovernanceServices(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Connect the governance engines to the governance services using the request types.
         */
        super.createRequestTypes(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Attach the core Lovelace services (the popularity profiler) to the Babbage Analytical Engine as catalog targets.
         */
        super.addLovelaceCatalogTargets(ContentPackDefinition.CORE_CONTENT_PACK);

        /*
         * Create a helper process for Apache Kafka.
         */
        List<String> additionalSolutionComponents = new ArrayList<>();

        String solutionComponentGUID = this.deleteAsCatalogTargetGovernanceActionProcess("ApacheKafkaTopic",
                                                                                         DeployedImplementationType.APACHE_KAFKA_TOPIC,
                                                                                         "https://egeria-project.org/egeria-solutions/leveraging-apache-kafka/overview/",
                                                                                         RequestTypeDefinition.DELETE_KAFKA_TOPIC);

        additionalSolutionComponents.add(solutionComponentGUID);

        /*
         * Create a sample process
         */
        solutionComponentGUID = this.createDailyGovernanceActionProcess();
        additionalSolutionComponents.add(solutionComponentGUID);

        /*
         * Define the solution components for this solution.
         */
        this.addSolutionBlueprints(ContentPackDefinition.CORE_CONTENT_PACK, additionalSolutionComponents);
        this.addSolutionLinkingWires(ContentPackDefinition.CORE_CONTENT_PACK);


        /*
         * Saving the GUIDs means that the guids in the archive are stable between runs of the archive writer.
         */
        archiveHelper.saveGUIDs();
        archiveHelper.saveUsedGUIDs();
    }


    /**
     * Add a valid metadata value for the dataType property.
     * <br>
     * DataType is not an enum type in the repository: dataType is a string property, and it holds the data
     * type's display name ({@code string}, {@code localdate}, {@code map<string,string>}), so that is the
     * preferred value rather than the Java constant's name that {@link #addOpenMetadataEnumValidNames} uses.
     * The value is not tied to any one type, because many types have a dataType property - schema attributes,
     * data fields, data classes and valid values among them.  The values that a Bitol data contract's data
     * fields use are added separately, for DataField alone.
     *
     * @param dataType data type to add
     */
    private void addDataType(DataType dataType)
    {
        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put(OpenMetadataProperty.IS_DEFAULT_VALUE.name, Boolean.toString(dataType.isDefault()));
        additionalProperties.put("descriptionGUID", dataType.getDescriptionGUID());

        super.addValidMetadataValue(null,
                                    dataType.getDisplayName(),
                                    dataType.getDescription(),
                                    OpenMetadataProperty.DATA_TYPE.name,
                                    DataType.STRING.getDisplayName(),
                                    null,
                                    null,
                                    dataType.getDisplayName(),
                                    dataType.getOrdinal(),
                                    dataType.isDefault(),
                                    true,
                                    additionalProperties);
    }


    /**
     * Set up a valid value list for an enum based on its names.
     *
     * @param enumConsumingProperty attribute name
     * @param enumTypeName          type name for enum
     * @param openMetadataEnums     list of valid values
     */
    protected void addOpenMetadataEnumValidNames(String                 enumConsumingProperty,
                                                 String                 enumTypeName,
                                                 List<OpenMetadataEnum> openMetadataEnums)
    {
        for (OpenMetadataEnum enumValue : openMetadataEnums)
        {
            Map<String, String> additionalProperties = new HashMap<>();

            additionalProperties.put(OpenMetadataProperty.IS_DEFAULT_VALUE.name, Boolean.toString(enumValue.isDefault()));
            additionalProperties.put(OpenMetadataProperty.OPEN_METADATA_TYPE_NAME.name, enumTypeName);

            super.addValidMetadataValue(null,
                                        enumValue.getDisplayName(),
                                        enumValue.getDescription(),
                                        enumConsumingProperty,
                                        enumTypeName,
                                        null,
                                        null,
                                        enumValue.name(),
                                        enumValue.getOrdinal(),
                                        enumValue.isDefault(),
                                        true,
                                        additionalProperties);
        }
    }


    /**
     * Loop through the server template definitions creating the specified templates.
     */
    private void addEndpointCatalogTemplates()
    {
        for (EndpointTemplateDefinition templateDefinition : EndpointTemplateDefinition.values())
        {
            createEndpointCatalogTemplate(templateDefinition.getTemplateGUID(),
                                          templateDefinition.getTemplateName(),
                                          templateDefinition.getTemplateDescription(),
                                          templateDefinition.getTemplateVersionIdentifier(),
                                          templateDefinition.getDeployedImplementationType(),
                                          templateDefinition.getServerName(),
                                          templateDefinition.getEndpointDescription(),
                                          templateDefinition.getNetworkAddress(),
                                          templateDefinition.getProtocol(),
                                          templateDefinition.getPlaceholders());
        }
    }


    private void addMacBookProCatalogTemplate()
    {
        final String guid       = "32a9fd56-85c9-47fe-a211-9da3871bf4da";

        Map<String, Object> fileSystemProperties = archiveHelper.getFileSystemProperties("APFS", "Enabled");

        createHostCatalogTemplate(guid,
                                  DeployedImplementationType.MACBOOK_PRO,
                                  DeployedImplementationType.UNIX_FILE_SYSTEM,
                                  "Local File System",
                                  fileSystemProperties);
    }


    private void addFileSystemTemplate()
    {
        final String guid       = "522f228c-097c-4f90-9efc-26c1f2696f87";

        Map<String, Object> fileSystemProperties = archiveHelper.getFileSystemProperties(PlaceholderProperty.FORMAT.getPlaceholder(),
                                                                                         PlaceholderProperty.ENCRYPTION.getPlaceholder());

        createSoftwareCapabilityCatalogTemplate(guid,
                                                DeployedImplementationType.FILE_SYSTEM,
                                                null,
                                                PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder(),
                                                PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                fileSystemProperties,
                                                null,
                                                PlaceholderProperty.getFileSystemPlaceholderPropertyTypes());
    }


    private void addUNIXFileSystemTemplate()
    {
        final String guid = "27117270-8667-41d0-a99a-9118f9b60199";

        Map<String, Object> fileSystemProperties = archiveHelper.getFileSystemProperties(PlaceholderProperty.FORMAT.getPlaceholder(),
                                                                                         PlaceholderProperty.ENCRYPTION.getPlaceholder());

        createSoftwareCapabilityCatalogTemplate(guid,
                                                DeployedImplementationType.UNIX_FILE_SYSTEM,
                                                null,
                                                PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder(),
                                                PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                fileSystemProperties,
                                                null,
                                                PlaceholderProperty.getFileSystemPlaceholderPropertyTypes());
    }


    /**
     * Add a new valid values record for an open metadata type.
     *
     * @param openMetadataType preferred value
     */
    private void addOpenMetadataType(OpenMetadataType openMetadataType)
    {
        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put("typeGUID", openMetadataType.typeGUID);

        if (openMetadataType.beanClass != null)
        {
            additionalProperties.put("beanClass", openMetadataType.beanClass.getName());
        }

        String parentSetGUID = this.getParentSet(OpenMetadataProperty.OPEN_METADATA_TYPE_NAME.name);

        String qualifiedName = constructValidValueQualifiedName(null,
                                                                OpenMetadataProperty.OPEN_METADATA_TYPE_NAME.name,
                                                                null,
                                                                openMetadataType.typeName);

        String validValueGUID = this.archiveHelper.addValidValue(openMetadataType.descriptionGUID,
                                                                 parentSetGUID,
                                                                 parentSetGUID,
                                                                 OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                                                 OpenMetadataType.VALID_VALUE_DEFINITION.typeName,
                                                                 null,
                                                                 OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                                                 qualifiedName,
                                                                 Category.OPEN_METADATA_TYPES.getName(),
                                                                 OpenMetadataProperty.OPEN_METADATA_TYPE_NAME.name,
                                                                 openMetadataType.typeName,
                                                                 openMetadataType.description,
                                                                 null,
                                                                 null,
                                                                 DataType.STRING.getDisplayName(),
                                                                 OpenMetadataValidValues.OPEN_METADATA_ECOSYSTEM_SCOPE,
                                                                 openMetadataType.typeName,
                                                                 openMetadataType.wikiURL,
                                                                 true,
                                                                 openMetadataType.ordinal(),
                                                                 false,
                                                                 additionalProperties);

        assert(openMetadataType.descriptionGUID.equals(validValueGUID));
    }



    /**
     * Add a new valid values record for an open metadata property.
     *
     * @param openMetadataProperty preferred values
     */
    private void addOpenMetadataProperty(OpenMetadataProperty openMetadataProperty)
    {
        String parentSetGUID = this.getParentSet(OpenMetadataProperty.PROPERTY_NAME.name);

        /*
         * The default value is the value to assume when the property is not set.
         */
        Map<String, String> additionalProperties = null;

        if (openMetadataProperty.defaultValue != null)
        {
            additionalProperties = new HashMap<>();

            additionalProperties.put(OpenMetadataProperty.DEFAULT_VALUE.name, openMetadataProperty.defaultValue);
        }

        String qualifiedName = constructValidValueQualifiedName(null,
                                                                OpenMetadataProperty.PROPERTY_NAME.name,
                                                                null,
                                                                openMetadataProperty.name);

        String validValueGUID = this.archiveHelper.addValidValue(openMetadataProperty.descriptionGUID,
                                                                 parentSetGUID,
                                                                 parentSetGUID,
                                                                 OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                                                 OpenMetadataType.VALID_VALUE_DEFINITION.typeName,
                                                                 null,
                                                                 OpenMetadataType.VALID_METADATA_VALUE.typeName,
                                                                 qualifiedName,
                                                                 Category.OPEN_METADATA_TYPES.getName(),
                                                                 OpenMetadataProperty.PROPERTY_NAME.name,
                                                                 openMetadataProperty.name,
                                                                 openMetadataProperty.description,
                                                                 null,
                                                                 openMetadataProperty.example,
                                                                 openMetadataProperty.type,
                                                                 OpenMetadataValidValues.OPEN_METADATA_ECOSYSTEM_SCOPE,
                                                                 openMetadataProperty.name,
                                                                 null,
                                                                 true,
                                                                 openMetadataProperty.ordinal(),
                                                                 false,
                                                                 additionalProperties);

        assert(openMetadataProperty.descriptionGUID.equals(validValueGUID));
    }



    /**
     * Add reference data that describes a specific assignment type.
     *
     * @param name               the name of the assignment type
     * @param description                description of the type
     * @param descriptionGUID           guid of the type
     */
    private void addAssignmentType(String name,
                                   String description,
                                   String descriptionGUID)
    {

        String qualifiedName = constructValidValueQualifiedName(null,
                                                                OpenMetadataProperty.ASSIGNMENT_TYPE.name,
                                                                null,
                                                                name);

        this.archiveHelper.setGUID(qualifiedName, descriptionGUID);

        this.addValidMetadataValue(name,
                                   description,
                                   OpenMetadataProperty.ASSIGNMENT_TYPE.name,
                                   null,
                                   null,
                                   name);
    }



    /**
     * Add reference data for an attribute name.
     *
     * @param attributeName   name of the attribute
     * @param attributeDescription  description of the attribute
     */
    private void addAttributeName(String attributeName,
                                  String attributeDescription)
    {
        this.addValidMetadataValue(attributeName,
                                   attributeDescription,
                                   OpenMetadataProperty.PROPERTY_NAME.name,
                                   null,
                                   null,
                                   attributeName);
    }


    /**
     * Create a sample governance action process.
     */
    private String createDailyGovernanceActionProcess()
    {
        final String qualifiedName = "Egeria::DailyGovernanceActionProcess";
        final String displayName = "Daily Governance Action Process";
        final String summary = "Determines which day of the week it is today, and puts out a message on the audit log matching the assigned task for the day of the week.";
        final String url = "https://egeria-project.org/concepts/guard/";

        String processGUID = archiveHelper.addGovernanceDefinition(OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                   qualifiedName,
                                                                   null,
                                                                   displayName,
                                                                   summary,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   0,
                                                                   url,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null);

        String processComponentGUID = archiveHelper.addSolutionComponent(OpenMetadataType.SOLUTION_COMPONENT.typeName,
                                                                         OpenMetadataType.SOLUTION_COMPONENT.typeName + "::" + qualifiedName,
                                                                         "DAILY-PROCESS",
                                                                         displayName,
                                                                         summary,
                                                                         versionName,
                                                                         SolutionComponentType.MULTI_STEP_PROCESS.getSolutionComponentType(),
                                                                         DeployedImplementationType.GOVERNANCE_ACTION_PROCESS.getDeployedImplementationType(),
                                                                         url,
                                                                         null,
                                                                         null);

        archiveHelper.addSolutionComponentActorRelationship(EgeriaRoleDefinition.OPEN_METADATA_USER.getGUID(),
                                                            processComponentGUID,
                                                            "requests daily process",
                                                            "A user wishing to run the daily process can request its execution.");

        String step1GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::GetDayOfWeek",
                                                                        "Get the day of the Week",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step1GUID != null)
        {
            archiveHelper.addGovernanceActionExecutor(step1GUID,
                                                      RequestTypeDefinition.GET_DAY_OF_WEEK.getGovernanceRequestType(),
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addGovernanceActionProcessFlow(processGUID, null, null, step1GUID);
        }

        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID,
                                                         RequestTypeDefinition.GET_DAY_OF_WEEK.getSolutionComponentGUID(),
                                                         "step 1", "Get the data of the week.", null);


        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID,
                                                         RequestTypeDefinition.WRITE_AUDIT_LOG.getSolutionComponentGUID(),
                                                         "step 2", "Output the daily task.", null);


        String step2GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::MondayTask",
                                                                        "Output Monday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step2GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Monday is: Wash");
            archiveHelper.addGovernanceActionExecutor(step2GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.MONDAY.getName(), false, step2GUID);
        }

        String step3GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::TuesdayTask",
                                                                        "Output Tuesday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step3GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Tuesday is: Iron");
            archiveHelper.addGovernanceActionExecutor(step3GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.TUESDAY.getName(), false, step3GUID);
        }

        String step4GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::WednesdayTask",
                                                                        "Output Wednesday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step4GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Wednesday is: Mend");
            archiveHelper.addGovernanceActionExecutor(step4GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.WEDNESDAY.getName(), false, step4GUID);
        }

        String step5GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::ThursdayTask",
                                                                        "Output Thursday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step5GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Thursday is: Market");
            archiveHelper.addGovernanceActionExecutor(step5GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.THURSDAY.getName(), false, step5GUID);
        }

        String step6GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::FridayTask",
                                                                        "Output Friday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step6GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Friday is: Clean");
            archiveHelper.addGovernanceActionExecutor(step6GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.FRIDAY.getName(), false, step6GUID);
        }

        String step7GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::SaturdayTask",
                                                                        "Output Saturday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step7GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Saturday is: Bake");
            archiveHelper.addGovernanceActionExecutor(step7GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.SATURDAY.getName(), false, step7GUID);
        }


        String step8GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::SundayTask",
                                                                        "Output Sunday's task",
                                                                        null,
                                                                        0,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step8GUID != null)
        {
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(WriteAuditLogRequestParameter.MESSAGE_TEXT.getName(), "Action For Sunday is: Rest");
            archiveHelper.addGovernanceActionExecutor(step8GUID,
                                                      RequestTypeDefinition.WRITE_AUDIT_LOG.getGovernanceRequestType(),
                                                      requestParameters,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      GovernanceEngineDefinition.STEWARDSHIP_ENGINE.getGUID());

            archiveHelper.addNextGovernanceActionProcessStep(step1GUID, DaysOfWeekGuard.SUNDAY.getName(), false, step8GUID);
        }

        return processComponentGUID;
    }


    /**
     * Creates ExceptionType definitions.
     */
    private void writeExceptionTypes()
    {
        final String methodName = "writeExceptionTypes";

        for (ExceptionTypeDefinition exceptionTypeDefinition : ExceptionTypeDefinition.values())
        {
            archiveHelper.setGUID(exceptionTypeDefinition.getQualifiedName(), exceptionTypeDefinition.getGUID());

            String guid = archiveHelper.addGovernanceDefinition(OpenMetadataType.EXCEPTION_TYPE.typeName,
                                                                exceptionTypeDefinition.getQualifiedName(),
                                                                exceptionTypeDefinition.getIdentifier(),
                                                                exceptionTypeDefinition.getDisplayName(),
                                                                exceptionTypeDefinition.getSummary(),
                                                                exceptionTypeDefinition.getDescription(),
                                                                exceptionTypeDefinition.getScope().getPreferredValue(),
                                                                exceptionTypeDefinition.getDetails(),
                                                                exceptionTypeDefinition.getDomainIdentifier(),
                                                                null,
                                                                null,
                                                                null,
                                                                null,
                                                                null,
                                                                List.of("Ivor Padlock"),
                                                                null,
                                                                null);

            assert (exceptionTypeDefinition.getGUID().equals(guid));

            if (exceptionTypeDefinition.isTemplate())
            {
                archiveHelper.addTemplateClassification(exceptionTypeDefinition.getGUID(),
                                                        exceptionTypeDefinition.getTemplateName(),
                                                        exceptionTypeDefinition.getTemplateDescription(),
                                                        "V1.0",
                                                        null,
                                                        methodName);
            }
        }
    }


    /**
     * Creates CertificationType definitions for standards that organizations commonly work towards.
     */
    private void writeCertificationTypes()
    {
        for (CertificationTypeDefinition certificationTypeDefinition : CertificationTypeDefinition.values())
        {
            archiveHelper.setGUID(certificationTypeDefinition.getQualifiedName(), certificationTypeDefinition.getGUID());

            String guid = archiveHelper.addGovernanceDefinition(OpenMetadataType.CERTIFICATION_TYPE.typeName,
                                                                certificationTypeDefinition.getQualifiedName(),
                                                                certificationTypeDefinition.getIdentifier(),
                                                                certificationTypeDefinition.getDisplayName(),
                                                                certificationTypeDefinition.getSummary(),
                                                                certificationTypeDefinition.getDescription(),
                                                                certificationTypeDefinition.getScope(),
                                                                certificationTypeDefinition.getUsage(),
                                                                certificationTypeDefinition.getDomainIdentifier(),
                                                                certificationTypeDefinition.getURL(),
                                                                null,
                                                                certificationTypeDefinition.getImplications(),
                                                                null,
                                                                null,
                                                                null,
                                                                null,
                                                                null);

            assert (certificationTypeDefinition.getGUID().equals(guid));
        }
    }


    /**
     * Creates the Threat definitions for the six categories of the STRIDE threat modelling method.
     */
    private void writeStrideThreats()
    {
        for (StrideThreatDefinition strideThreatDefinition : StrideThreatDefinition.values())
        {
            archiveHelper.setGUID(strideThreatDefinition.getQualifiedName(), strideThreatDefinition.getGUID());

            String guid = archiveHelper.addGovernanceDefinition(OpenMetadataType.THREAT.typeName,
                                                                strideThreatDefinition.getQualifiedName(),
                                                                strideThreatDefinition.getIdentifier(),
                                                                strideThreatDefinition.getDisplayName(),
                                                                strideThreatDefinition.getSummary(),
                                                                strideThreatDefinition.getSummary(),
                                                                null,
                                                                strideThreatDefinition.getUsage(),
                                                                strideThreatDefinition.getDomainIdentifier(),
                                                                null,
                                                                null,
                                                                strideThreatDefinition.getImplications(),
                                                                null,
                                                                null,
                                                                null,
                                                                null,
                                                                null);

            assert (strideThreatDefinition.getGUID().equals(guid));
        }
    }


    /**
     * Main program to initiate the archive writer for the connector types for data store connectors supported by
     * the Egeria project.
     *
     * @param args ignored
     */
    public static void main(String[] args)
    {
        try
        {
            CorePackArchiveWriter archiveWriter = new CorePackArchiveWriter();

            archiveWriter.writeOpenMetadataArchive();
        }
        catch (Exception error)
        {
            System.err.println("Exception: " + error);
            System.exit(-1);
        }
    }

    /**
     * Register the vocabularies of the Bitol Open Data Contract Standard (ODCS) and Open Data Product Standard (ODPS)
     * as valid metadata values.  The Bitol connectors store these values in the properties named here, so the valid
     * values both document what a stored value means and let a user interface offer the standard choices.
     * The standards allow other values as well, so none of the valid value sets is closed.
     */
    private void addBitolValidValues()
    {
        String bitolPrefix = "bitol.";

        /*
         * Data quality rules created from ODCS quality checks.
         */
        for (DataContractQualityType value : DataContractQualityType.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.CHECK_TYPE.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_QUALITY_RULE.typeName, null, value.getValue(), value.ordinal());
        }
        for (DataContractQualityMetric value : DataContractQualityMetric.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.METRIC.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_QUALITY_RULE.typeName, null, value.getValue(), value.ordinal());
        }
        for (DataContractQualityDimension value : DataContractQualityDimension.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.QUALITY_DIMENSION.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_QUALITY_RULE.typeName, null, value.getValue(), value.ordinal());
        }
        for (DataContractQualitySeverity value : DataContractQualitySeverity.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.SEVERITY.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_QUALITY_RULE.typeName, null, value.getValue(), value.ordinal());
        }
        for (DataContractSLADriver value : DataContractSLADriver.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.BUSINESS_IMPACT.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_QUALITY_RULE.typeName, null, value.getValue(), value.ordinal());
        }
        for (DataContractComparisonOperator value : DataContractComparisonOperator.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.COMPARISON_OPERATOR.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_QUALITY_RULE.typeName, null, value.getValue(), value.ordinal());
        }

        /*
         * Data fields created from ODCS schema properties: the semantic role.  A data field's dataType takes
         * the DataType values added with the other open metadata enums; an ODCS logical type is kept in the
         * field's additional properties, and the data contract generator maps a dataType to a logical type for
         * a field that has none.
         */

        this.addValidMetadataValue(bitolPrefix + "semanticType", "The semantic role that the ODCS schema property plays: column, measure or dimension.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, OpenMetadataType.DATA_FIELD.typeName, null, bitolPrefix + "semanticType");

        for (DataContractSemanticType value : DataContractSemanticType.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, DataType.STRING.getDisplayName(), OpenMetadataType.DATA_FIELD.typeName, bitolPrefix + "semanticType", value.getValue(), value.ordinal());
        }

        /*
         * Digital products created from ODPS documents: the architectural type.
         */
        this.addValidMetadataValue(bitolPrefix + "type", "The architectural type of the ODPS data product.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, OpenMetadataType.DIGITAL_PRODUCT.typeName, null, bitolPrefix + "type");

        for (DataProductType value : DataProductType.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, DataType.STRING.getDisplayName(), OpenMetadataType.DIGITAL_PRODUCT.typeName, bitolPrefix + "type", value.getValue(), value.ordinal());
        }

        /*
         * The kind of Bitol document an element was catalogued from.
         */
        this.addValidMetadataValue(bitolPrefix + "kind", "The kind of Bitol document that the element was catalogued from.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, null, null, bitolPrefix + "kind");
        this.addValidMetadataValue(BitolDocument.DATA_CONTRACT_KIND, "An Open Data Contract Standard (ODCS) data contract.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, DataType.STRING.getDisplayName(), null, bitolPrefix + "kind", BitolDocument.DATA_CONTRACT_KIND, 0);
        this.addValidMetadataValue(BitolDocument.DATA_PRODUCT_KIND, "An Open Data Product Standard (ODPS) data product.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, DataType.STRING.getDisplayName(), null, bitolPrefix + "kind", BitolDocument.DATA_PRODUCT_KIND, 1);

        /*
         * Endpoints created from ODCS servers and ODPS management ports.
         */
        this.addValidMetadataValue(bitolPrefix + "type", "The type of server named in an ODCS data contract.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, OpenMetadataType.ENDPOINT.typeName, null, bitolPrefix + "type");

        for (DataContractServerType value : DataContractServerType.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, DataType.STRING.getDisplayName(), OpenMetadataType.ENDPOINT.typeName, bitolPrefix + "type", value.getValue(), value.ordinal());
        }

        this.addValidMetadataValue(bitolPrefix + "content", "The content served by an ODPS management port.", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, OpenMetadataType.ENDPOINT.typeName, null, bitolPrefix + "content");

        for (DataProductManagementPortContent value : DataProductManagementPortContent.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, DataType.STRING.getDisplayName(), OpenMetadataType.ENDPOINT.typeName, bitolPrefix + "content", value.getValue(), value.ordinal());
        }
        for (DataProductManagementPortType value : DataProductManagementPortType.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.PROTOCOL.name, DataType.STRING.getDisplayName(), OpenMetadataType.ENDPOINT.typeName, null, value.getValue(), value.ordinal());
        }

        /*
         * Contact details created from Bitol support channels.
         */
        for (BitolSupportTool value : BitolSupportTool.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.CONTACT_METHOD_SERVICE.name, DataType.STRING.getDisplayName(), OpenMetadataType.CONTACT_DETAILS.typeName, null, value.getValue(), value.ordinal());
        }
        for (BitolSupportScope value : BitolSupportScope.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.CONTACT_TYPE.name, DataType.STRING.getDisplayName(), OpenMetadataType.CONTACT_DETAILS.typeName, null, value.getValue(), value.ordinal());
        }

        /*
         * External references created from Bitol authoritative definitions: the definition type is the label of the link.
         */
        for (BitolAuthoritativeDefinitionType value : BitolAuthoritativeDefinitionType.values())
        {
            this.addValidMetadataValue(value.getValue(), value.getDescription(), OpenMetadataProperty.LABEL.name, DataType.STRING.getDisplayName(), OpenMetadataType.EXTERNAL_REFERENCE_LINK_RELATIONSHIP.typeName, null, value.getValue(), value.ordinal());
        }
    }


    /**
     * Add a sample information supply chain that exercises every area of the information supply chain mermaid graph:
     * a solution component for each deployment status (plus one with the Promise classification, which starts the chain) for the Design and
     * Status areas, digital products for the Data Mesh area, data and process assets for the Data Fabric area, and infrastructure and a software capability
     * for the System Fabric area.  Everything is named "SAMPLE" so that it is obvious that it is not real content.
     */
    private void addSampleInformationSupplyChain()
    {
        final String iscQName = "SAMPLE-InformationSupplyChain:Deployment-Status-Demonstration";

        String iscGUID = archiveHelper.addInformationSupplyChain(null,
                                                                 false,
                                                                 null,
                                                                 OpenMetadataType.INFORMATION_SUPPLY_CHAIN.typeName,
                                                                 iscQName,
                                                                 "SAMPLE Information Supply Chain - Deployment Status Demonstration",
                                                                 "A sample information supply chain that is only here to show how the areas of an information supply chain are displayed.  It does not describe a real information supply chain and may be deleted.",
                                                                 "SAMPLE-ISC-001",
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null);

        archiveHelper.addMemberToCollection(ContentCollectionDefinition.EGERIA_SUPPLY_CHAINS.getGUID(), iscGUID, null);

        /*
         * One solution component for each deployment status, plus one that carries the Promise classification.
         * They are chained together with solution linking wires that belong to the supply chain.
         */
        Map<String, DeploymentStatus> componentStatuses = new LinkedHashMap<>();

        componentStatuses.put("Promise", DeploymentStatus.PROPOSED);
        componentStatuses.put("Proposed", DeploymentStatus.PROPOSED);
        componentStatuses.put("Under Development", DeploymentStatus.UNDER_DEVELOPMENT);
        componentStatuses.put("Development Complete", DeploymentStatus.DEVELOPMENT_COMPLETE);
        componentStatuses.put("Approved For Deployment", DeploymentStatus.APPROVED_FOR_DEPLOYMENT);
        componentStatuses.put("Rejected", DeploymentStatus.REJECTED);
        componentStatuses.put("Standby", DeploymentStatus.STANDBY);
        componentStatuses.put("Active", DeploymentStatus.ACTIVE);
        componentStatuses.put("Disabled", DeploymentStatus.DISABLED);
        componentStatuses.put("Failed", DeploymentStatus.FAILED);
        componentStatuses.put("Other", DeploymentStatus.OTHER);

        String              previousComponentGUID = null;
        Map<String, String> componentGUIDs        = new HashMap<>();

        for (String statusName : componentStatuses.keySet())
        {
            DeploymentStatus deploymentStatus = componentStatuses.get(statusName);
            boolean          isPromise        = "Promise".equals(statusName);
            String           displayName      = "SAMPLE Solution Component - " + statusName;
            String           userDefinedStatus = null;

            if (deploymentStatus == DeploymentStatus.OTHER)
            {
                userDefinedStatus = "Awaiting vendor";
            }

            String componentGUID = archiveHelper.addSolutionComponent(null,
                                                                      "SAMPLE-SolutionComponent:" + statusName.replace(' ', '-'),
                                                                      null,
                                                                      displayName,
                                                                      "A sample solution component with a deployment status of " + statusName + ".  It is only here to show how the status of a solution component is displayed.",
                                                                      null,
                                                                      null,
                                                                      null,
                                                                      deploymentStatus,
                                                                      userDefinedStatus,
                                                                      null,
                                                                      null,
                                                                      null,
                                                                      isPromise ? archiveHelper.getPromiseClassification(deploymentStatus) : null);

            archiveHelper.addMemberToCollection(iscGUID, componentGUID, null);
            componentGUIDs.put(statusName, componentGUID);

            if (previousComponentGUID != null)
            {
                archiveHelper.addSolutionLinkingWireRelationship(previousComponentGUID,
                                                                 componentGUID,
                                                                 "sample flow",
                                                                 "A sample link between two sample solution components.",
                                                                 List.of(iscQName));
            }

            previousComponentGUID = componentGUID;
        }

        /*
         * Data fabric: a source file, a process and a target data set.
         */
        String sourceFileGUID = archiveHelper.addDataAsset(OpenMetadataType.DATA_FILE.typeName,
                                                           "SAMPLE-DataFile:Source",
                                                           "SAMPLE Source Data File",
                                                           "/samples/sample-source.csv",
                                                           null,
                                                           null,
                                                           null,
                                                           null,
                                                           "A sample data file that is only here to show the data fabric area of an information supply chain.",
                                                           null,
                                                           null,
                                                           null,
                                                           null);

        String processGUID = archiveHelper.addProcessAsset(OpenMetadataType.PROCESS.typeName,
                                                           "SAMPLE-Process:Load",
                                                           "SAMPLE Load Process",
                                                           null,
                                                           null,
                                                           null,
                                                           null,
                                                           null,
                                                           "A sample process that is only here to show the data fabric area of an information supply chain.",
                                                           null,
                                                           null,
                                                           null,
                                                           null,
                                                           null,
                                                           null);

        String targetDataSetGUID = archiveHelper.addDataAsset(OpenMetadataType.DATA_SET.typeName,
                                                              "SAMPLE-DataSet:Target",
                                                              "SAMPLE Target Data Set",
                                                              null,
                                                              null,
                                                              null,
                                                              null,
                                                              null,
                                                              "A sample data set that is only here to show the data fabric area of an information supply chain.",
                                                              null,
                                                              null,
                                                              null,
                                                              null);

        /*
         * A validation process that runs after the load, and an action the load requests.  The action is anchored
         * to the solution component that is under development, so it shows the anchor link in the data fabric.
         */
        String validateProcessGUID = archiveHelper.addProcessAsset(OpenMetadataType.PROCESS.typeName,
                                                                   "SAMPLE-Process:Validate",
                                                                   "SAMPLE Validate Process",
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   "A sample process that is only here to show a control flow in the data fabric area of an information supply chain.",
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null);

        String reviewActionGUID = archiveHelper.addAnchoredAsset(OpenMetadataType.ACTION.typeName,
                                                                 componentGUIDs.get("Under Development"),
                                                                 OpenMetadataType.SOLUTION_COMPONENT.typeName,
                                                                 OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                 null,
                                                                 "SAMPLE-Action:Review-Load",
                                                                 "SAMPLE Review Load Action",
                                                                 null,
                                                                 "A sample action that is only here to show an action requester relationship, and a solution component anchor, in the data fabric area of an information supply chain.",
                                                                 null,
                                                                 null,
                                                                 null);

        /*
         * Data mapping: a column in the source file that is copied to a column in the target data set.  Each column
         * is anchored to its asset, which shows the anchor links in the data mapping area.
         */
        String sourceColumnGUID = archiveHelper.addSchemaAttribute(sourceFileGUID,
                                                                   OpenMetadataType.DATA_FILE.typeName,
                                                                   null,
                                                                   null,
                                                                   "SAMPLE-SchemaAttribute:Source-Customer-Id",
                                                                   "SAMPLE Source Column - Customer Id",
                                                                   null,
                                                                   "A sample column that is only here to show the data mapping area of an information supply chain.",
                                                                   "string",
                                                                   0,
                                                                   null,
                                                                   null);

        String targetColumnGUID = archiveHelper.addSchemaAttribute(targetDataSetGUID,
                                                                   OpenMetadataType.DATA_SET.typeName,
                                                                   null,
                                                                   null,
                                                                   "SAMPLE-SchemaAttribute:Target-Customer-Id",
                                                                   "SAMPLE Target Column - Customer Id",
                                                                   null,
                                                                   "A sample column that is only here to show the data mapping area of an information supply chain.",
                                                                   "string",
                                                                   0,
                                                                   null,
                                                                   null);

        /*
         * System fabric: a host and a database manager running on it.  The database manager is anchored to the
         * solution component whose development is complete, so it shows the anchor link in the system fabric.
         */
        String hostGUID = archiveHelper.addInfrastructureAsset(OpenMetadataType.HOST.typeName,
                                                               "SAMPLE-Host:Server",
                                                               "SAMPLE Host",
                                                               null,
                                                               null,
                                                               null,
                                                               null,
                                                               null,
                                                               "A sample host that is only here to show the system fabric area of an information supply chain.",
                                                               DeploymentStatus.ACTIVE,
                                                               null,
                                                               null,
                                                               null,
                                                               null);

        String databaseManagerGUID = archiveHelper.addSoftwareCapability(OpenMetadataType.DATABASE_MANAGER.typeName,
                                                                         "SAMPLE-DatabaseManager:Database-Manager",
                                                                         "SAMPLE Database Manager",
                                                                         "A sample software capability that is only here to show the system fabric area of an information supply chain.",
                                                                         null,
                                                                         null,
                                                                         null,
                                                                         null,
                                                                         null,
                                                                         null,
                                                                         (List<Classification>) null,
                                                                         componentGUIDs.get("Development Complete"),
                                                                         OpenMetadataType.SOLUTION_COMPONENT.typeName,
                                                                         OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                         null);

        /*
         * Data mesh: a provider product that packages the target data set and a consumer product that depends on it.
         * The consumer product is anchored to the proposed solution component, and anchors an extract product that
         * also depends on the provider, so the data mesh shows both kinds of anchor link.
         */
        String providerProductGUID = archiveHelper.addCollection(OpenMetadataType.DIGITAL_PRODUCT.typeName,
                                                                 null,
                                                                 OpenMetadataType.DIGITAL_PRODUCT.typeName,
                                                                 OpenMetadataType.COLLECTION.typeName,
                                                                 null,
                                                                 null,
                                                                 "SAMPLE-DigitalProduct:Provider",
                                                                 "SAMPLE Digital Product - Provider",
                                                                 "A sample digital product that is only here to show the data mesh area of an information supply chain.",
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null);

        String consumerProductGUID = archiveHelper.addCollection(OpenMetadataType.DIGITAL_PRODUCT.typeName,
                                                                 componentGUIDs.get("Proposed"),
                                                                 OpenMetadataType.SOLUTION_COMPONENT.typeName,
                                                                 OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                 null,
                                                                 null,
                                                                 "SAMPLE-DigitalProduct:Consumer",
                                                                 "SAMPLE Digital Product - Consumer",
                                                                 "A sample digital product that depends on the sample provider product.  It is only here to show the data mesh area of an information supply chain.",
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 null);

        archiveHelper.addLineageRelationship(targetDataSetGUID, providerProductGUID, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName, "sample packaged as", iscQName);
        /*
         * A DigitalProductDependency has the dependent (consuming) product at end 1 and the product it depends on at end 2,
         * so, unlike the data lineage relationships, it points against the flow of data.
         */
        archiveHelper.addLineageRelationship(consumerProductGUID, providerProductGUID, OpenMetadataType.DIGITAL_PRODUCT_DEPENDENCY_RELATIONSHIP.typeName, "sample depends on", iscQName);

        archiveHelper.addLineageRelationship(sourceFileGUID, processGUID, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, "sample extract", iscQName);
        archiveHelper.addLineageRelationship(processGUID, targetDataSetGUID, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, "sample load", iscQName);
        archiveHelper.addLineageRelationship(targetDataSetGUID, databaseManagerGUID, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName, "sample hosted by", iscQName);
        archiveHelper.addLineageRelationship(databaseManagerGUID, hostGUID, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName, "sample runs on", iscQName);

        String extractProductGUID = archiveHelper.addCollection(OpenMetadataType.DIGITAL_PRODUCT.typeName,
                                                                consumerProductGUID,
                                                                OpenMetadataType.DIGITAL_PRODUCT.typeName,
                                                                OpenMetadataType.COLLECTION.typeName,
                                                                null,
                                                                null,
                                                                "SAMPLE-DigitalProduct:Extract",
                                                                "SAMPLE Digital Product - Extract",
                                                                "A sample digital product that is anchored to the sample consumer product.  It is only here to show the data mesh area of an information supply chain.",
                                                                null,
                                                                null,
                                                                null,
                                                                null);

        archiveHelper.addLineageRelationship(extractProductGUID, providerProductGUID, OpenMetadataType.DIGITAL_PRODUCT_DEPENDENCY_RELATIONSHIP.typeName, "sample extracts from", iscQName);
        archiveHelper.addLineageRelationship(processGUID, validateProcessGUID, OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName, "sample then validate", iscQName);
        archiveHelper.addLineageRelationship(processGUID, reviewActionGUID, OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName, "sample requests review", iscQName);
        archiveHelper.addLineageRelationship(sourceColumnGUID, targetColumnGUID, OpenMetadataType.DATA_MAPPING_RELATIONSHIP.typeName, "sample copy", iscQName);

        /*
         * The solution components are implemented by an element in each layer.
         */
        archiveHelper.addImplementedByRelationship(componentGUIDs.get("Active"), processGUID, null, "sample loader", null, null, iscQName);
        archiveHelper.addImplementedByRelationship(componentGUIDs.get("Approved For Deployment"), providerProductGUID, null, "sample product", null, null, iscQName);
        archiveHelper.addImplementedByRelationship(componentGUIDs.get("Standby"), hostGUID, null, "sample platform", null, null, iscQName);
    }
}
