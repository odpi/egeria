/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.opentypes;


import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentMatch;
import org.odpi.openmetadata.frameworks.openmetadata.enums.Regenerability;
import org.odpi.openmetadata.frameworks.openmetadata.enums.SealStatus;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveBuilder;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveHelper;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchiveType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.*;
import org.odpi.openmetadata.repositoryservices.ffdc.OMRSErrorCode;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.OMRSLogicErrorException;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * OpenMetadataTypesArchive6_4 builds an open metadata archive containing all the standard open metadata types.
 * These types have hardcoded dates and guids so that however many times this archive is rebuilt, it will
 * produce the same content.
 * <p>
 * Details of the open metadata types are documented on the wiki:
 * <a href="https://egeria-project.org/types/">The Open Metadata Type System</a>
 * </p>
 * <p>
 * There are 8 areas, each covering a different topic area of metadata.  The module breaks down the process of creating
 * the models into the areas and then the individual models to simplify the maintenance of this class
 * </p>
 */
public class OpenMetadataTypesArchive6_4
{
    /*
     * This is the header information for the archive.
     */
    private static final String                  archiveGUID        = "bce3b0a0-662a-4f87-b8dc-844078a11a6e";
    private static final String                  archiveName        = "Open Metadata Types";
    private static final String                  archiveDescription = "Standard types for open metadata repositories.";
    private static final OpenMetadataArchiveType archiveType        = OpenMetadataArchiveType.CONTENT_PACK;
    private static final String                  archiveVersion     = "7.0-SNAPSHOT";
    private static final String                  originatorName     = "Egeria";
    private static final String                  originatorLicense  = "Apache-2.0";
    private static final Date                    creationDate       = new Date(1769277597779L);

    /*
     * Specific values for initializing TypeDefs
     */
    private static final long   versionNumber = 1L;
    private static final String versionName   = "7.0-SNAPSHOT";


    private final OMRSArchiveBuilder archiveBuilder;
    private final OMRSArchiveHelper  archiveHelper;

    /**
     * Default constructor sets up the archive builder.  This in turn sets up the header for the archive.
     */
    public OpenMetadataTypesArchive6_4()
    {
        this.archiveBuilder = new OMRSArchiveBuilder(archiveGUID,
                                                     archiveName,
                                                     archiveDescription,
                                                     archiveType,
                                                     archiveVersion,
                                                     originatorName,
                                                     originatorLicense,
                                                     creationDate,
                                                     null);

        this.archiveHelper = new OMRSArchiveHelper(archiveBuilder,
                                                   archiveGUID,
                                                   originatorName,
                                                   creationDate,
                                                   versionNumber,
                                                   versionName);
    }


    /**
     * Chained constructor sets up the archive builder.  This in turn sets up the header for the archive.
     *
     * @param archiveBuilder accumulator for types
     */
    public OpenMetadataTypesArchive6_4(OMRSArchiveBuilder archiveBuilder)
    {
        this.archiveBuilder = archiveBuilder;

        this.archiveHelper = new OMRSArchiveHelper(archiveBuilder,
                                                   archiveGUID,
                                                   originatorName,
                                                   creationDate,
                                                   versionNumber,
                                                   versionName);
    }


    /**
     * Return the unique identifier for this archive.
     *
     * @return String guid
     */
    public String getArchiveGUID()
    {
        return archiveGUID;
    }


    /**
     * Returns the open metadata type archive containing all the standard open metadata types.
     *
     * @return populated open metadata archive object
     */
    public OpenMetadataArchive getOpenMetadataArchive()
    {
        final String methodName = "getOpenMetadataArchive";

        if (this.archiveBuilder != null)
        {
            /*
             * Build the type archive.
             */
            this.getOriginalTypes();

            /*
             * The completed archive is ready to be packaged up and returned
             */
            return this.archiveBuilder.getOpenMetadataArchive();
        }
        else
        {
            /*
             * This is a logic error since it means the creation of the archive builder threw an exception
             * in the constructor and so this object should not be used.
             */
            throw new OMRSLogicErrorException(OMRSErrorCode.ARCHIVE_UNAVAILABLE.getMessageDefinition(),
                                              this.getClass().getName(),
                                              methodName);
        }
    }


    /**
     * Add the types from this archive to the archive builder supplied in the
     * constructor.
     */
    public void getOriginalTypes()
    {
        OpenMetadataTypesArchive6_3 previousTypes = new OpenMetadataTypesArchive6_3(archiveBuilder);

        /*
         * Pull the types from previous releases.
         */
        previousTypes.getOriginalTypes();

        /*
         * New types for this release
         */
        update0010BaseModel();
        update0013Actions();
        add0018Decisions();
        update0130Projects();
        update0205ConnectionLinkage();
        add0208DataValues();
        update0265AnalyticsAssets();
        update0280SoftwareDevelopmentAssets();
        update0350RelatedTerms();
        update0360Contexts();
        update0370SemanticAssignment();
        update0438NamingStandards();
        update0463EngineActions();
        update0464DynamicIntegrationGroups();
        update0465DuplicateProcessing();
        update0507ExternalSchemaType();
        add0520ProcessSchemas();
        add0538DirectorySchemas();
        add0565DesignModelBoundaries();
        update0581DataFieldImplementation();
        add0583FolderLayoutSemantics();
        update0610Annotations();
        update0615SchemaExtraction();
        update0620ResourceProfiling();
        update0690RequestForAction();
        add0740SolutionBoundaries();
    }

    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * The fingerprint and hash attributes move up to Referenceable so that any referenceable can record a
     * value that represents its content.  StampedRelationship provides the same attributes for relationships
     * and becomes the supertype for LineageRelationship, Certification, License and Exception.
     */
    private void update0010BaseModel()
    {
        this.archiveBuilder.addTypeDefPatch(updateReferenceableEntity());
        this.archiveBuilder.addTypeDefPatch(updateAssetEntity());
        this.archiveBuilder.addTypeDefPatch(updateAnchorsClassification());

        this.archiveBuilder.addRelationshipDef(getStampedRelationship());
        this.archiveBuilder.addTypeDefPatch(updateLineageRelationship());
        this.archiveBuilder.addTypeDefPatch(updateCertificationRelationship());
        this.archiveBuilder.addTypeDefPatch(updateLicenseRelationship());
        this.archiveBuilder.addTypeDefPatch(updateExceptionRelationship());
    }


    /**
     * Add the ownership attributes to the Anchors classification.  They are copied from the Ownership classification of
     * the anchor, so that the access that comes from owning the anchor can be determined without retrieving it.
     *
     * @return patch
     */
    private TypeDefPatch updateAnchorsClassification()
    {
        /*
         * Create the Patch
         */
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.OWNER));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.OWNER_TYPE_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.OWNER_PROPERTY_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.USER_IDS));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /**
     * Referenceable gains the fingerprint and hash attributes that were previously defined in FingerprintAnnotation.
     *
     * @return patch
     */
    private TypeDefPatch updateReferenceableEntity()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.REFERENCEABLE.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.FINGERPRINT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.FINGERPRINT_ALGORITHM));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.HASH));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.HASH_ALGORITHM));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /**
     * Asset gains the artifactRole attribute, which describes the role that the asset plays in the work that it
     * is part of.
     *
     * @return patch
     */
    private TypeDefPatch updateAssetEntity()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ASSET.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ARTIFACT_ROLE));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /**
     * StampedRelationship is a labeled relationship that can carry a fingerprint and/or hash that represents
     * its content.
     *
     * @return relationship definition
     */
    private RelationshipDef getStampedRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.STAMPED_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "stampedEnd1";
        final String                     end1AttributeDescription     = "End 1 of the stamped relationship.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.OPEN_METADATA_ROOT.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "stampedEnd2";
        final String                     end2AttributeDescription     = "End 2 of the stamped relationship.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.OPEN_METADATA_ROOT.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.FINGERPRINT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.FINGERPRINT_ALGORITHM));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.HASH));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.HASH_ALGORITHM));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * LineageRelationship becomes a StampedRelationship so that it can carry a fingerprint and/or hash.  It also
     * gains the innerPaths attribute, which names the files inside a data set that is stored as many files (a
     * compound asset) that the relationship is about.
     *
     * @return patch
     */
    private TypeDefPatch updateLineageRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.LINEAGE_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.STAMPED_RELATIONSHIP.typeName));

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.INNER_PATHS));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /**
     * Certification becomes a StampedRelationship so that it can carry a fingerprint and/or hash.
     *
     * @return patch
     */
    private TypeDefPatch updateCertificationRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.STAMPED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }


    /**
     * License becomes a StampedRelationship so that it can carry a fingerprint and/or hash.
     *
     * @return patch
     */
    private TypeDefPatch updateLicenseRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.LICENSE_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.STAMPED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }


    /**
     * Exception becomes a StampedRelationship so that it can carry a fingerprint and/or hash.
     *
     * @return patch
     */
    private TypeDefPatch updateExceptionRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.EXCEPTION_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.STAMPED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * An action target can name the connection to use if the element to work on is an asset with more than one.
     */
    private void update0013Actions()
    {
        this.archiveBuilder.addTypeDefPatch(updateActionTargetRelationship());
    }


    /**
     * ActionTarget gains connectionName.
     *
     * @return patch
     */
    private TypeDefPatch updateActionTargetRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONNECTION_NAME));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * Decisions, the assessments that contributed to them, and their outcomes.
     */
    private void add0018Decisions()
    {
        this.archiveBuilder.addEntityDef(getDecisionEntity());

        this.archiveBuilder.addRelationshipDef(getOutcomeRelationship());
        this.archiveBuilder.addRelationshipDef(getAssessmentRelationship());
    }


    /**
     * A Decision documents a decision that has been made.
     *
     * @return entity definition
     */
    private EntityDef getDecisionEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.DECISION,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SUMMARY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SCOPE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.USAGE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.IMPORTANCE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DISPOSITION));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.IMPLICATIONS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.NOTES));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.START_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.LAST_REVIEW_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.NEXT_REVIEW_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.EXPIRY_TIME));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /**
     * Outcome links a decision to an element that represents an outcome of the decision.
     *
     * @return relationship definition
     */
    private RelationshipDef getOutcomeRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.OUTCOME_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "associatedDecisions";
        final String                     end1AttributeDescription     = "The decisions that this element is an outcome of.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DECISION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "decisionOutcomes";
        final String                     end2AttributeDescription     = "The elements that represent the outcomes of the decision.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.IMPORTANCE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DISPOSITION));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * Assessment links an element that was assessed to the decision that the assessment contributed to.
     * It is a multi-link relationship since the same element may be assessed many times for the same decision.
     *
     * @return relationship definition
     */
    private RelationshipDef getAssessmentRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.ASSESSMENT_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        /*
         * There can be many relationships of this type between the same two elements.
         */
        relationshipDef.setMultiLink(true);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "inputsToDecision";
        final String                     end1AttributeDescription     = "The elements that were assessed to make the decision.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "assessmentDecisions";
        final String                     end2AttributeDescription     = "The decisions that an assessment of this element contributed to.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DECISION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ASSESSOR));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ASSESSOR_TYPE_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ASSESSOR_PROPERTY_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ASSESSMENT_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.EXPIRY_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.NOTES));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ADDITIONAL_PROPERTIES));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * Elements that a project is working on.
     */
    private void update0130Projects()
    {
        this.archiveBuilder.addRelationshipDef(getProjectTargetRelationship());
    }


    /**
     * ProjectTarget identifies an element that the project is to work on.
     *
     * @return relationship definition
     */
    private RelationshipDef getProjectTargetRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.PROJECT_TARGET_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "workedOnByProjects";
        final String                     end1AttributeDescription     = "The projects that are working on this element.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PROJECT.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "projectTargets";
        final String                     end2AttributeDescription     = "The elements that the project is to work on.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A connection can be given a name in the context of the resource it connects to.
     */
    private void update0205ConnectionLinkage()
    {
        this.archiveBuilder.addTypeDefPatch(updateResourceConnectionRelationship());
    }


    /**
     * ResourceConnection gains the connectionName attribute, which is used to choose between the connections of
     * a resource that has more than one.
     *
     * @return patch
     */
    private TypeDefPatch updateResourceConnectionRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONNECTION_NAME));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * Data values that are stored, or referenced, in open metadata.
     */
    private void add0208DataValues()
    {
        this.archiveBuilder.addEntityDef(getDataValueEntity());
        this.archiveBuilder.addEntityDef(getLiteralDataValueEntity());

        this.archiveBuilder.addRelationshipDef(getDataValueSourceRelationship());
        this.archiveBuilder.addRelationshipDef(getProcessingVariableRelationship());
        this.archiveBuilder.addRelationshipDef(getEmbeddedDataValueRelationship());
    }


    /**
     * A DataValue describes a particular data value.  This may be a primitive value or a complex value such as an array,
     * map, nested structure, multidimensional cube, or graph.
     *
     * @return entity definition
     */
    private EntityDef getDataValueEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.DATA_VALUE,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_ASSET.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DATA_FORMAT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.LENGTH));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DATA_TYPE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.USAGE));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /**
     * A LiteralDataValue is a data value where the data is stored in the open metadata element.
     *
     * @return entity definition
     */
    private EntityDef getLiteralDataValueEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.LITERAL_DATA_VALUE,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_VALUE.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DATA_VALUE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DATA_VALUE_LIST));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DATA_VALUE_MAP));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /**
     * DataValueSource links a data value to the asset for the digital resource where the data is stored.
     *
     * @return relationship definition
     */
    private RelationshipDef getDataValueSourceRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.DATA_VALUE_SOURCE_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "providesDataValues";
        final String                     end1AttributeDescription     = "The data values that are stored in the digital resource.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_VALUE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "dataValueSources";
        final String                     end2AttributeDescription     = "The assets for the digital resources where the data is stored.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.ASSET.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * ProcessingVariable links an element to a data value that is used to configure its processing.
     *
     * @return relationship definition
     */
    private RelationshipDef getProcessingVariableRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "dataValueUses";
        final String                     end1AttributeDescription     = "The elements that use the data value to configure their processing.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "processingVariables";
        final String                     end2AttributeDescription     = "The data values used to configure the processing of the element.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_VALUE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.POSITION));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * EmbeddedDataValue links a data value to another data value that is embedded in it.
     *
     * @return relationship definition
     */
    private RelationshipDef getEmbeddedDataValueRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.EMBEDDED_DATA_VALUE_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "parentDataValues";
        final String                     end1AttributeDescription     = "The data values that this data value is embedded in.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_VALUE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "embeddedDataValues";
        final String                     end2AttributeDescription     = "The data values that are embedded in this data value.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_VALUE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.POSITION));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * Identify the element holding the files for a branch of a source code repository.
     */
    private void update0280SoftwareDevelopmentAssets()
    {
        this.archiveBuilder.addClassificationDef(getBranchClassification());
    }


    /**
     * Branch identifies the element that holds the files for a specific branch of a source code repository.
     *
     * @return classification def
     */
    private ClassificationDef getBranchClassification()
    {
        ClassificationDef classificationDef = archiveHelper.getClassificationDef(OpenMetadataType.BRANCH_CLASSIFICATION,
                                                                                 null,
                                                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                                 false);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DISPLAY_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SCOPE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.PURPOSE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.URL));

        classificationDef.setPropertiesDefinition(properties);

        return classificationDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * The related term relationships gain the label attribute by inheriting from LabeledRelationship, and two
     * new relationships, MoreDetail and FollowOn, support navigation through the terms of a glossary.
     */
    private void update0350RelatedTerms()
    {
        this.archiveBuilder.addTypeDefPatch(updateRelatedTermRelationship());
        this.archiveBuilder.addTypeDefPatch(updateSynonymRelationship());
        this.archiveBuilder.addTypeDefPatch(updateAntonymRelationship());
        this.archiveBuilder.addTypeDefPatch(updatePreferredTermRelationship());
        this.archiveBuilder.addTypeDefPatch(updateReplacementTermRelationship());
        this.archiveBuilder.addTypeDefPatch(updateISARelationshipRelationship());
        this.archiveBuilder.addRelationshipDef(getMoreDetailRelationship());
        this.archiveBuilder.addRelationshipDef(getFollowOnRelationship());
    }

    /**
     * RelatedTerm gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateRelatedTermRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.RELATED_TERM_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /**
     * Synonym gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateSynonymRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.SYNONYM_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /**
     * Antonym gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateAntonymRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ANTONYM_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /**
     * PreferredTerm gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updatePreferredTermRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.PREFERRED_TERM_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /**
     * ReplacementTerm gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateReplacementTermRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.REPLACEMENT_TERM_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /**
     * ISARelationship gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateISARelationshipRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ISA_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /**
     * MoreDetail links a glossary term to a glossary term that describes a more detailed concept than the parent term.
     *
     * @return relationship definition
     */
    private RelationshipDef getMoreDetailRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.MORE_DETAIL_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "summarizes";
        final String                     end1AttributeDescription     = "Glossary terms that describe a more general concept that this glossary term provides more detail for.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.GLOSSARY_TERM.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "digsDeeper";
        final String                     end2AttributeDescription     = "Glossary terms that describe a more detailed concept than this glossary term.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.GLOSSARY_TERM.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes - label and description come from LabeledRelationship.
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.EXPRESSION));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFIDENCE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.STEWARD));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SOURCE));
        properties.add(archiveHelper.getEnumTypeDefAttribute(OpenMetadataProperty.TERM_RELATIONSHIP_STATUS));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }

    /**
     * FollowOn links a glossary term to a glossary term that describes a related topic that may be of interest if the parent term is interesting.
     *
     * @return relationship definition
     */
    private RelationshipDef getFollowOnRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.FOLLOW_ON_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "introduces";
        final String                     end1AttributeDescription     = "Glossary terms that lead on to this glossary term.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.GLOSSARY_TERM.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "learnMore";
        final String                     end2AttributeDescription     = "Glossary terms that describe related topics that may be of interest to someone reading this glossary term.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.GLOSSARY_TERM.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes - label and description come from LabeledRelationship.
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.EXPRESSION));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFIDENCE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.STEWARD));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SOURCE));
        properties.add(archiveHelper.getEnumTypeDefAttribute(OpenMetadataProperty.TERM_RELATIONSHIP_STATUS));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }

    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * UsedInContext gains the label attribute by inheriting from LabeledRelationship.
     */
    private void update0360Contexts()
    {
        this.archiveBuilder.addTypeDefPatch(updateUsedInContextRelationship());
    }

    /**
     * UsedInContext gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateUsedInContextRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.USED_IN_CONTEXT_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }

    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * SemanticAssignment gains the label attribute by inheriting from LabeledRelationship.
     */
    private void update0370SemanticAssignment()
    {
        this.archiveBuilder.addTypeDefPatch(updateSemanticAssignmentRelationship());
    }

    /**
     * SemanticAssignment gains the label attribute by inheriting from LabeledRelationship.
     *
     * @return patch
     */
    private TypeDefPatch updateSemanticAssignmentRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);
        typeDefPatch.setSuperType(this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName));

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A layout standard rule requires the files and directories beneath a directory to follow a defined layout.
     */
    private void update0438NamingStandards()
    {
        this.archiveBuilder.addEntityDef(getLayoutStandardRuleEntity());
    }


    /**
     * LayoutStandardRule is a governance rule that requires the files and directories beneath a directory to follow
     * the layout described by a DataFolderLayoutSpecification.  The rule is linked to the specification using the
     * DataFolderLayoutDefinition relationship and to each directory it applies to using the GovernedBy relationship.
     *
     * @return entity definition
     */
    private EntityDef getLayoutStandardRuleEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.LAYOUT_STANDARD_RULE,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.GOVERNANCE_RULE.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ENFORCEMENT_MODE));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * An engine action records the governance zones that the elements created by its governance service are
     * placed in.  The zones are passed on to the engine actions that follow it in a governance action process.
     */
    private void update0463EngineActions()
    {
        this.archiveBuilder.addTypeDefPatch(updateEngineActionEntity());
    }


    /**
     * EngineAction gains defaultZoneMembership.
     *
     * @return patch
     */
    private TypeDefPatch updateEngineActionEntity()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ENGINE_ACTION.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A catalog target records the governance zones that the elements an integration connector creates for
     * the target are placed in.
     */
    private void update0464DynamicIntegrationGroups()
    {
        this.archiveBuilder.addTypeDefPatch(updateCatalogTargetRelationship());
    }


    /**
     * CatalogTarget gains defaultZoneMembership.
     *
     * @return patch
     */
    private TypeDefPatch updateCatalogTargetRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * PeerDuplicateLink gains the evidence for a link between two elements where one appears to be a copy of
     * the other: how their content compares, which is likely to be the original, and the counts of the
     * members that were compared.
     */
    private void update0465DuplicateProcessing()
    {
        this.archiveBuilder.addEnumDef(getContentMatchEnum());
        this.archiveBuilder.addTypeDefPatch(updatePeerDuplicateLinkRelationship());
    }


    /**
     * ContentMatch records how the content of two elements compares.
     *
     * @return enum def
     */
    private EnumDef getContentMatchEnum()
    {
        EnumDef enumDef = archiveHelper.getEmptyEnumDef(ContentMatch.getOpenTypeGUID(),
                                                        ContentMatch.getOpenTypeName(),
                                                        ContentMatch.getOpenTypeDescription(),
                                                        ContentMatch.getOpenTypeDescriptionGUID(),
                                                        ContentMatch.getOpenTypeDescriptionWiki());

        ArrayList<EnumElementDef> elementDefs = new ArrayList<>();
        EnumElementDef            elementDef;

        for (ContentMatch enumValue : ContentMatch.values())
        {
            elementDef = archiveHelper.getEnumElementDef(enumValue.getOrdinal(),
                                                         enumValue.name(),
                                                         enumValue.getDescription(),
                                                         enumValue.getDescriptionGUID());

            elementDefs.add(elementDef);

            if (enumValue.isDefault())
            {
                enumDef.setDefaultValue(elementDef);
            }
        }

        enumDef.setElementDefs(elementDefs);

        return enumDef;
    }


    /**
     * PeerDuplicateLink gains the attributes that describe how the content of the two linked elements compares.
     *
     * @return patch
     */
    private TypeDefPatch updatePeerDuplicateLinkRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.PEER_DUPLICATE_LINK.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getEnumTypeDefAttribute(OpenMetadataProperty.CONTENT_MATCH));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.LIKELY_SOURCE_GUID));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEMBERS_MATCHED));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEMBERS_DIFFERING));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEMBERS_ONLY_AT_END1));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEMBERS_ONLY_AT_END2));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * LinkedExternalSchemaType gains the compositionRelationshipType attribute so that it can record how the
     * schema element is composed with the reusable schema type: extends or includes.
     */
    private void update0507ExternalSchemaType()
    {
        this.archiveBuilder.addTypeDefPatch(updateLinkedExternalSchemaTypeRelationship());
    }


    /**
     * Add compositionRelationshipType to LinkedExternalSchemaType.
     *
     * @return patch
     */
    private TypeDefPatch updateLinkedExternalSchemaTypeRelationship()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.LINKED_EXTERNAL_SCHEMA_TYPE_RELATIONSHIP.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.COMPOSITION_RELATIONSHIP_TYPE));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * The types of data values that are used to initialize a process when it runs.
     */
    private void add0520ProcessSchemas()
    {
        this.archiveBuilder.addRelationshipDef(getSupportedVariableTypeRelationship());
    }


    /**
     * SupportedVariableType describes a type of data value that is used to initialize/configure an element such as a process.
     *
     * @return relationship definition
     */
    private RelationshipDef getSupportedVariableTypeRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.SUPPORTED_VARIABLE_TYPE_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "processVariableTypeUses";
        final String                     end1AttributeDescription     = "The elements that are configured with data values of this type.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "processVariableTypes";
        final String                     end2AttributeDescription     = "The types of data values used to configure the element.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.SCHEMA_TYPE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.POSITION));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MIN_CARDINALITY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MAX_CARDINALITY));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A directory schema describes the path names of the files and directories found beneath a directory.
     */
    private void add0538DirectorySchemas()
    {
        this.archiveBuilder.addEntityDef(getDirectorySchemaTypeEntity());
        this.archiveBuilder.addEntityDef(getPathSegmentAttributeEntity());
    }


    /**
     * DirectorySchemaType describes the path names of the files and directories found beneath a directory.  It is
     * attached to the FileFolder for the directory using the Schema relationship, and its top-level path segments
     * are attached to it using the AttributeForSchema relationship.  The rules that the path names should follow
     * are described by a DataFolderLayoutSpecification.
     *
     * @return entity definition
     */
    private EntityDef getDirectorySchemaTypeEntity()
    {
        return archiveHelper.getDefaultEntityDef(OpenMetadataType.DIRECTORY_SCHEMA_TYPE,
                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.ROOT_SCHEMA_TYPE.typeName));
    }


    /**
     * PathSegmentAttribute describes the files or directories of one kind found at one place beneath a directory.
     * The segments for the next level down are attached to it using the NestedSchemaAttribute relationship.
     *
     * @return entity definition
     */
    private EntityDef getPathSegmentAttributeEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.SCHEMA_ATTRIBUTE.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SEGMENT_TYPE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.NAME_PATTERN));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MULTIPLE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ARTIFACT_ROLE));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A data field can be linked to the data values that have been found for it.
     */
    private void update0581DataFieldImplementation()
    {
        this.archiveBuilder.addRelationshipDef(getDataFieldValueRelationship());
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A folder layout specification describes a standard layout for the files and directories beneath a data folder:
     * which names are allowed, which are required and what the variable parts of a name mean.
     */
    private void add0583FolderLayoutSemantics()
    {
        this.archiveBuilder.addEntityDef(getDataFolderLayoutSpecificationEntity());
        this.archiveBuilder.addEntityDef(getPathSegmentSpecificationEntity());

        this.archiveBuilder.addRelationshipDef(getPathGrammarRelationship());
        this.archiveBuilder.addRelationshipDef(getAllowedPathSegmentRelationship());
        this.archiveBuilder.addRelationshipDef(getRequiredPathSegmentRelationship());
        this.archiveBuilder.addRelationshipDef(getUncheckedPathSegmentRelationship());
        this.archiveBuilder.addRelationshipDef(getPathSegmentTokenRelationship());
        this.archiveBuilder.addRelationshipDef(getPathSegmentContentRelationship());
        this.archiveBuilder.addRelationshipDef(getDataFolderLayoutExtensionRelationship());
        this.archiveBuilder.addRelationshipDef(getDataFolderLayoutDefinitionRelationship());
        this.archiveBuilder.addRelationshipDef(getDirectorySchemaTypeDefinitionRelationship());
        this.archiveBuilder.addRelationshipDef(getPathSegmentDefinitionRelationship());
    }


    /**
     * A specification of a standard layout for the files and directories beneath a data folder.
     *
     * @return entity definition
     */
    private EntityDef getDataFolderLayoutSpecificationEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.APPLIES_TO));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /**
     * A specification of the name of one kind of file or directory in a data folder layout.
     *
     * @return entity definition
     */
    private EntityDef getPathSegmentSpecificationEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SEGMENT_TYPE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.NAME_PATTERN));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.TOKEN_SEPARATOR));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.KEY_SEPARATOR));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ARTIFACT_ROLE));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /**
     * Links a data folder layout specification to a path segment specification that it declares.
     *
     * @return relationship definition
     */
    private RelationshipDef getPathGrammarRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "declaredInLayoutSpecifications";
        final String                     end1AttributeDescription     = "The data folder layout specifications that declare the path segment.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "declaredPathSegments";
        final String                     end2AttributeDescription     = "The path segments declared by the data folder layout specification.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * Links a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
     *
     * @return relationship definition
     */
    private RelationshipDef getAllowedPathSegmentRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "allowedWithinFolders";
        final String                     end1AttributeDescription     = "The folders (a data folder layout specification, for the top-level folder, or a directory path segment) that the path segment is allowed in.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "allowedPathSegments";
        final String                     end2AttributeDescription     = "The path segments that are allowed directly inside the folder.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MULTIPLE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.BASIS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFIDENCE));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * Links a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
     *
     * @return relationship definition
     */
    private RelationshipDef getRequiredPathSegmentRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "requiredWithinFolders";
        final String                     end1AttributeDescription     = "The folders (a data folder layout specification, for the top-level folder, or a directory path segment) that the path segment is required in.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "requiredPathSegments";
        final String                     end2AttributeDescription     = "The path segments that are required directly inside the folder.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.FOR_EACH_TOKENS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.WHEN_PRESENT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.WHEN_ABSENT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CATEGORY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.BASIS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFIDENCE));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * Links a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.
     *
     * @return relationship definition
     */
    private RelationshipDef getUncheckedPathSegmentRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "uncheckedWithinFolders";
        final String                     end1AttributeDescription     = "The folders (a data folder layout specification, for the top-level folder, or a directory path segment) that the path segment is not checked in.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "uncheckedPathSegments";
        final String                     end2AttributeDescription     = "The path segments that are not checked when they are found directly inside the folder.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.BASIS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFIDENCE));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * Links a path segment specification to the data field that describes one of the tokens in its name pattern.
     *
     * @return relationship definition
     */
    private RelationshipDef getPathSegmentTokenRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "tokenInPathSegments";
        final String                     end1AttributeDescription     = "The path segments that use the data field as a token in their name pattern.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "pathSegmentTokens";
        final String                     end2AttributeDescription     = "The data fields that describe the tokens in the name pattern of the path segment.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FIELD.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.TOKEN_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.POSITION));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.RECORD_VALUE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.TOKEN_KEY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.OPTIONAL));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.WHEN_TOKEN_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.WHEN_VALUES));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.REQUIRED_WHEN_TOKEN_NAME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.REQUIRED_WHEN_VALUES));

        relationshipDef.setPropertiesDefinition(properties);

        return relationshipDef;
    }


    /**
     * Links a path segment specification for a file to the data structure that describes the fields that the content of the file must have.
     *
     * @return relationship definition
     */
    private RelationshipDef getPathSegmentContentRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "contentOfPathSegments";
        final String                     end1AttributeDescription     = "The path segments for the files whose content is described by the data structure.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "pathSegmentContents";
        final String                     end2AttributeDescription     = "The data structures that describe the fields that the content of a matching file must have.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_STRUCTURE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * Links a data field to a data value that is a value of the data field.
     *
     * @return relationship definition
     */
    private RelationshipDef getDataFieldValueRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.DATA_FIELD_VALUE_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "valueOfDataFields";
        final String                     end1AttributeDescription     = "The data fields that the data value is a value of.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FIELD.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "dataFieldValues";
        final String                     end2AttributeDescription     = "The data values that are values of the data field.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_VALUE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * Links a data folder layout specification to a data folder layout specification that it extends.
     *
     * @return relationship definition
     */
    private RelationshipDef getDataFolderLayoutExtensionRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "dataFolderLayoutExtensions";
        final String                     end1AttributeDescription     = "The data folder layout specifications that extend this one.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "extendsDataFolderLayouts";
        final String                     end2AttributeDescription     = "The data folder layout specifications that this one extends.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * Links a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.
     *
     * @return relationship definition
     */
    private RelationshipDef getDataFolderLayoutDefinitionRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "layoutGovernanceDefinitions";
        final String                     end1AttributeDescription     = "The governance definitions that require the data folder layout.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.GOVERNANCE_DEFINITION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "dataFolderLayoutDefinitions";
        final String                     end2AttributeDescription     = "The data folder layout specifications required by the governance definition.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * Links a data folder layout specification to a directory schema type whose path names were matched against it.
     *
     * @return relationship definition
     */
    private RelationshipDef getDirectorySchemaTypeDefinitionRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "matchedToLayoutSpecifications";
        final String                     end1AttributeDescription     = "The data folder layout specifications that the path names were matched against.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "matchingDirectorySchemaTypes";
        final String                     end2AttributeDescription     = "The directory schema types whose path names were matched against the specification.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /**
     * Links a path segment specification to a path segment attribute that describes files or directories that match it.
     *
     * @return relationship definition
     */
    private RelationshipDef getPathSegmentDefinitionRelationship()
    {
        RelationshipDef relationshipDef = archiveHelper.getBasicRelationshipDef(OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP,
                                                                                this.archiveBuilder.getRelationshipDef(OpenMetadataType.LABELED_RELATIONSHIP.typeName),
                                                                                ClassificationPropagationRule.NONE);

        RelationshipEndDef relationshipEndDef;

        /*
         * Set up end 1.
         */
        final String                     end1AttributeName            = "matchedToSegmentSpecifications";
        final String                     end1AttributeDescription     = "The path segment specifications that the files or directories match.";
        final String                     end1AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName),
                                                                 end1AttributeName,
                                                                 end1AttributeDescription,
                                                                 end1AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef1(relationshipEndDef);

        /*
         * Set up end 2.
         */
        final String                     end2AttributeName            = "matchingPathSegments";
        final String                     end2AttributeDescription     = "The path segment attributes that describe files or directories that match the specification.";
        final String                     end2AttributeDescriptionGUID = null;

        relationshipEndDef = archiveHelper.getRelationshipEndDef(this.archiveBuilder.getEntityDef(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName),
                                                                 end2AttributeName,
                                                                 end2AttributeDescription,
                                                                 end2AttributeDescriptionGUID,
                                                                 RelationshipEndCardinality.ANY_NUMBER);
        relationshipDef.setEndDef2(relationshipEndDef);

        return relationshipDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A parametric sweep groups the runs of the same processing that use different combinations of parameter values.
     * The classifications describe the files and directories that analytics work produces and consumes: content
     * that has been superseded, sealed, classified by its relevance or derived from other content.
     */
    private void update0265AnalyticsAssets()
    {
        this.archiveBuilder.addEntityDef(getParametricSweepEntity());

        this.archiveBuilder.addClassificationDef(getSupersededClassification());
        this.archiveBuilder.addClassificationDef(getContentRelevanceClassification());
        this.archiveBuilder.addEnumDef(getSealStatusEnum());
        this.archiveBuilder.addClassificationDef(getSealedClassification());
        this.archiveBuilder.addEnumDef(getRegenerabilityEnum());
        this.archiveBuilder.addClassificationDef(getDerivedDataClassification());
    }


    /**
     * ParametricSweep is a collection of runs of the same processing, such as an analytics model, where each run
     * uses a different combination of parameter values.
     *
     * @return entity definition
     */
    private EntityDef getParametricSweepEntity()
    {
        return archiveHelper.getDefaultEntityDef(OpenMetadataType.PARAMETRIC_SWEEP,
                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.COLLECTION.typeName));
    }


    /**
     * Superseded marks an element that describes something that has been replaced by a later version,
     * a restatement or a correction.
     *
     * @return classification def
     */
    private ClassificationDef getSupersededClassification()
    {
        ClassificationDef classificationDef = archiveHelper.getClassificationDef(OpenMetadataType.SUPERSEDED_CLASSIFICATION,
                                                                                 null,
                                                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                                 false);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SUPERSEDED_BY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.REASON));

        classificationDef.setPropertiesDefinition(properties);

        return classificationDef;
    }


    /**
     * ContentRelevance records the part that an element plays in the content that it belongs to - a primary
     * result, supporting material, an intermediate, scratch, a backup and so on - with the basis for that
     * judgement and the confidence in it.
     *
     * @return classification def
     */
    private ClassificationDef getContentRelevanceClassification()
    {
        ClassificationDef classificationDef = archiveHelper.getClassificationDef(OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION,
                                                                                 null,
                                                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                                 false);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.RELEVANCE_CLASS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.BASIS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFIDENCE));

        classificationDef.setPropertiesDefinition(properties);

        return classificationDef;
    }


    /**
     * SealStatus records what the last verification of sealed content found.
     *
     * @return enum def
     */
    private EnumDef getSealStatusEnum()
    {
        EnumDef enumDef = archiveHelper.getEmptyEnumDef(SealStatus.getOpenTypeGUID(),
                                                        SealStatus.getOpenTypeName(),
                                                        SealStatus.getOpenTypeDescription(),
                                                        SealStatus.getOpenTypeDescriptionGUID(),
                                                        SealStatus.getOpenTypeDescriptionWiki());

        ArrayList<EnumElementDef> elementDefs = new ArrayList<>();
        EnumElementDef            elementDef;

        for (SealStatus enumValue : SealStatus.values())
        {
            elementDef = archiveHelper.getEnumElementDef(enumValue.getOrdinal(),
                                                         enumValue.name(),
                                                         enumValue.getDescription(),
                                                         enumValue.getDescriptionGUID());

            elementDefs.add(elementDef);

            if (enumValue.isDefault())
            {
                enumDef.setDefaultValue(elementDef);
            }
        }

        enumDef.setElementDefs(elementDefs);

        return enumDef;
    }


    /**
     * Sealed records that the content described by an element was sealed, where the manifest listing its
     * members is, and what the last verification of the content against that manifest found.
     *
     * @return classification def
     */
    private ClassificationDef getSealedClassification()
    {
        ClassificationDef classificationDef = archiveHelper.getClassificationDef(OpenMetadataType.SEALED_CLASSIFICATION,
                                                                                 null,
                                                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                                 false);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SEALED_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.SEALED_BY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MANIFEST_REFERENCE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MANIFEST_FINGERPRINT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.FINGERPRINT_ALGORITHM));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.LAST_VERIFIED_TIME));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.LAST_VERIFIED_BY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.VERIFICATION_LEVEL));
        properties.add(archiveHelper.getEnumTypeDefAttribute(OpenMetadataProperty.SEAL_STATUS));

        classificationDef.setPropertiesDefinition(properties);

        return classificationDef;
    }


    /**
     * Regenerability records whether content can be produced again from its inputs.
     *
     * @return enum def
     */
    private EnumDef getRegenerabilityEnum()
    {
        EnumDef enumDef = archiveHelper.getEmptyEnumDef(Regenerability.getOpenTypeGUID(),
                                                        Regenerability.getOpenTypeName(),
                                                        Regenerability.getOpenTypeDescription(),
                                                        Regenerability.getOpenTypeDescriptionGUID(),
                                                        Regenerability.getOpenTypeDescriptionWiki());

        ArrayList<EnumElementDef> elementDefs = new ArrayList<>();
        EnumElementDef            elementDef;

        for (Regenerability enumValue : Regenerability.values())
        {
            elementDef = archiveHelper.getEnumElementDef(enumValue.getOrdinal(),
                                                         enumValue.name(),
                                                         enumValue.getDescription(),
                                                         enumValue.getDescriptionGUID());

            elementDefs.add(elementDef);

            if (enumValue.isDefault())
            {
                enumDef.setDefaultValue(elementDef);
            }
        }

        enumDef.setElementDefs(elementDefs);

        return enumDef;
    }


    /**
     * DerivedData records whether the content described by an element can be produced again: the process
     * that produces it, how many of that process's inputs were found to be present, and what it costs to run.
     *
     * @return classification def
     */
    private ClassificationDef getDerivedDataClassification()
    {
        ClassificationDef classificationDef = archiveHelper.getClassificationDef(OpenMetadataType.DERIVED_DATA_CLASSIFICATION,
                                                                                 null,
                                                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.REFERENCEABLE.typeName),
                                                                                 false);

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getEnumTypeDefAttribute(OpenMetadataProperty.REGENERABLE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.RECIPE_PROCESS_GUID));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.INPUT_COUNT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.INPUTS_PRESENT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.INPUTS_MISSING));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.INPUTS_NOT_MEASURED));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.REGENERATION_COST_HINT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.COST_HINT_BASIS));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.BASIS));

        classificationDef.setPropertiesDefinition(properties);

        return classificationDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A design model boundary organizes the content of a design model into a hierarchical structure.
     */
    private void add0565DesignModelBoundaries()
    {
        this.archiveBuilder.addEntityDef(getDesignModelBoundaryEntity());
    }


    /**
     * DesignModelBoundary is a collection of design model boundaries and design model elements.
     *
     * @return entity definition
     */
    private EntityDef getDesignModelBoundaryEntity()
    {
        return archiveHelper.getDefaultEntityDef(OpenMetadataType.DESIGN_MODEL_BOUNDARY,
                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.COLLECTION.typeName));
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A solution boundary organizes the components and roles of a solution blueprint into a hierarchical structure.
     */
    private void add0740SolutionBoundaries()
    {
        this.archiveBuilder.addEntityDef(getSolutionBoundaryEntity());
    }


    /**
     * SolutionBoundary is a collection of solution boundaries, solution components and roles.
     *
     * @return entity definition
     */
    private EntityDef getSolutionBoundaryEntity()
    {
        return archiveHelper.getDefaultEntityDef(OpenMetadataType.SOLUTION_BOUNDARY,
                                                 this.archiveBuilder.getEntityDef(OpenMetadataType.DESIGN_MODEL_BOUNDARY.typeName));
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * An annotation records what it describes, and when, how and how completely the measurement was made.
     */
    private void update0610Annotations()
    {
        this.archiveBuilder.addTypeDefPatch(updateAnnotationEntity());
    }


    /**
     * Annotation gains the annotationSubject attribute, which identifies what was measured or the value being
     * proposed.  With the annotationType and the element the annotation describes, it determines whether a
     * new annotation records the same finding as an existing one, which is then updated rather than duplicated.
     * The measurementScope, measurementState and measurementTime attributes record how much of the data was
     * measured, whether the measurement was made and when it was last made.
     *
     * @return patch
     */
    private TypeDefPatch updateAnnotationEntity()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.ANNOTATION.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.ANNOTATION_SUBJECT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEASUREMENT_SCOPE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEASUREMENT_STATE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.MEASUREMENT_TIME));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A directory structure annotation describes the layout found beneath a directory.
     */
    private void update0615SchemaExtraction()
    {
        this.archiveBuilder.addEntityDef(getDirectoryStructureAnnotationEntity());
    }


    /**
     * DirectoryStructureAnnotation describes the layout of the files and directories found beneath a directory.
     * For a directory with a layout standard it records the conformance score.  For a directory with none it records
     * the proposed layout, with the homogeneity of the directory tree, for a steward to confirm.
     *
     * @return entity definition
     */
    private EntityDef getDirectoryStructureAnnotationEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.ANNOTATION.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.PROPOSED_TEMPLATE));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.HOMOGENEITY));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CONFORMANCE_SCORE));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A fingerprint annotation can record a value that detects change in the files beneath a directory.
     */
    private void update0620ResourceProfiling()
    {
        this.archiveBuilder.addTypeDefPatch(updateFingerprintAnnotationEntity());
    }


    /**
     * FingerprintAnnotation gains the changeFingerprint attribute.  This is calculated from the names, sizes and
     * modification times of files, so that a survey can tell whether a directory has changed since it was last
     * surveyed.  It is separate from the fingerprint and hash attributes inherited from Referenceable, which
     * are reserved for values calculated from content.
     *
     * @return patch
     */
    private TypeDefPatch updateFingerprintAnnotationEntity()
    {
        TypeDefPatch typeDefPatch = archiveBuilder.getPatchForType(OpenMetadataType.FINGERPRINT_ANNOTATION.typeName);

        typeDefPatch.setUpdatedBy(originatorName);
        typeDefPatch.setUpdateTime(creationDate);

        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CHANGE_FINGERPRINT));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.CHANGE_FINGERPRINT_ALGORITHM));

        typeDefPatch.setPropertyDefinitions(properties);

        return typeDefPatch;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     */

    /**
     * A path violation annotation requests action on a file or directory that breaks a layout standard.
     */
    private void update0690RequestForAction()
    {
        this.archiveBuilder.addEntityDef(getPathViolationAnnotationEntity());
    }


    /**
     * PathViolationAnnotation is a request for action on a file or directory that breaks the layout standard for
     * its parent directory.
     *
     * @return entity definition
     */
    private EntityDef getPathViolationAnnotationEntity()
    {
        EntityDef entityDef = archiveHelper.getDefaultEntityDef(OpenMetadataType.PATH_VIOLATION_ANNOTATION,
                                                                this.archiveBuilder.getEntityDef(OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        /*
         * Build the attributes
         */
        List<TypeDefAttribute> properties = new ArrayList<>();

        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.RULE_VIOLATED));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.OFFENDING_PATH));
        properties.add(archiveHelper.getTypeDefAttribute(OpenMetadataProperty.EXPECTED_PATTERN));

        entityDef.setPropertiesDefinition(properties);

        return entityDef;
    }
}
