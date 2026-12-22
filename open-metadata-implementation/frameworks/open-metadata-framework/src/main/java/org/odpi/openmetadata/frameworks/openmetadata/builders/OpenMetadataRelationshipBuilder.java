/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.builders;

import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.OutcomeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.AssessmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.ProcessingVariableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.EmbeddedDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SupportedVariableTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.enums.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataSetContentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.SampleDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.SourcedFromProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.CapabilityAssetUseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.DeployedOnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.HostClusterMemberProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.OperatingPlatformUseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.RegisteredIntegrationConnectorProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.SupportedGovernanceServiceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ImpactedResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.CollectionMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ReportRunOfProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.communities.CrowdSourcingContributionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.EmbeddedConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ResourceConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.ContextEventImpactProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.RelatedContextEventProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataValueAssignmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.LinkedDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.AllowedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.RequiredPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.UncheckedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentTokenProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designmodels.ConceptBeadAttributeLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.LinkedExternalSchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designmodels.ConceptBeadRelationshipEndProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AgreementActorProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AgreementItemProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.ContractLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.DigitalSubscriberProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalidentifiers.ExternalIdLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.CitedDocumentLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.MediaReferenceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.glossaries.GlossaryTermRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.GovernanceActionExecutorProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.GovernanceActionProcessFlowProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.NextGovernanceActionProcessStepProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.TargetForGovernanceActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.implementations.ImplementedByProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.propertyfacets.ReferenceableFacetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.ResourceListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.DerivedSchemaTypeQueryTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.ForeignKeyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.GraphEdgeLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.AssociatedSecurityListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.MetadataCohortPeerProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.NetworkGatewayLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.SupportedSoftwareCapabilityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.solutions.SolutionLinkingWireProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationMatchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.validvalues.*;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.search.BasicOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

/**
 * Builds element properties for relationship property beans
 */
public class OpenMetadataRelationshipBuilder
{
    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Convert the properties bean into a new element properties bean, including the effectivity dates.
     * The properties bean is first checked for unrecognized properties.
     *
     * @param properties properties bean
     * @param options options from the caller that control whether unrecognized properties are rejected (default) or ignored
     * @return new element properties
     * @throws InvalidParameterException the properties bean includes unrecognized properties and strict property validation is requested
     */
    public NewElementProperties getNewElementProperties(RelationshipProperties properties,
                                                        BasicOptions options) throws InvalidParameterException
    {
        final String methodName = "getNewElementProperties";

        if (properties != null)
        {
            UnrecognizedPropertiesValidator.validate(properties, properties.getUnrecognizedProperties(), options, OpenMetadataRelationshipBuilder.class.getName(), methodName);
        }

        return this.getNewElementProperties(properties);
    }


    /**
     * Convert the specific properties into a set of element properties for the open metadata client.
     * The properties bean is first checked for unrecognized properties.
     *
     * @param properties supplied properties
     * @param options options from the caller that control whether unrecognized properties are rejected (default) or ignored
     * @return element properties
     * @throws InvalidParameterException the properties bean includes unrecognized properties and strict property validation is requested
     */
    public ElementProperties getElementProperties(RelationshipProperties properties,
                                                  BasicOptions options) throws InvalidParameterException
    {
        final String methodName = "getElementProperties";

        if (properties != null)
        {
            UnrecognizedPropertiesValidator.validate(properties, properties.getUnrecognizedProperties(), options, OpenMetadataRelationshipBuilder.class.getName(), methodName);
        }

        return this.getElementProperties(properties);
    }


    /**
     * Convert the properties beans into Element properties beans.  This is a bit fiddly to ensure the
     * effectivity dates are properly included for each relationship.
     *
     * @param relationshipProperties properties bean
     * @return new element properties
     */
    public NewElementProperties getNewElementProperties(RelationshipProperties relationshipProperties)
    {
        if (relationshipProperties != null)
        {
            NewElementProperties newElementProperties = new NewElementProperties(this.getElementProperties(relationshipProperties));

            newElementProperties.setEffectiveFrom(relationshipProperties.getEffectiveFrom());
            newElementProperties.setEffectiveTo(relationshipProperties.getEffectiveTo());

            return newElementProperties;
        }

        return null;
    }


    /**
     * Convert the specific properties into a set of element properties for the open metadata client.
     *
     * @param properties supplied properties
     * @return element properties
     */
    public ElementProperties getElementProperties(RelationshipProperties properties)
    {
        if (properties == null)
        {
            return null;
        }

        ElementProperties elementProperties = null;

        if (properties instanceof RelationshipElementProperties relationshipElementProperties)
        {
            if ((relationshipElementProperties.getPropertyValueMap() != null) && (!relationshipElementProperties.getPropertyValueMap().isEmpty()))
            {
                elementProperties = new ElementProperties();

                elementProperties.setPropertyValueMap(relationshipElementProperties.getPropertyValueMap());

                return elementProperties;
            }
        }
        else if (properties instanceof RelationshipBeanProperties relationshipBeanProperties)
        {
            if (properties instanceof LabeledRelationshipProperties labeledRelationshipProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.LABEL.name,
                                                                     labeledRelationshipProperties.getLabel());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     labeledRelationshipProperties.getDescription());

                if (properties instanceof ResourceConnectionProperties resourceConnectionProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.CONNECTION_NAME.name,
                                                                         resourceConnectionProperties.getConnectionName());
                }
                else if (properties instanceof StampedRelationshipProperties stampedRelationshipProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.FINGERPRINT.name,
                                                                         stampedRelationshipProperties.getFingerprint());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.FINGERPRINT_ALGORITHM.name,
                                                                         stampedRelationshipProperties.getFingerprintAlgorithm());

                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                       OpenMetadataProperty.HASH.name,
                                                                       stampedRelationshipProperties.getHash());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.HASH_ALGORITHM.name,
                                                                         stampedRelationshipProperties.getHashAlgorithm());

                    if (properties instanceof LineageRelationshipProperties lineageRelationshipProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                             lineageRelationshipProperties.getISCQualifiedName());
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.DERIVATION.name,
                                                                             lineageRelationshipProperties.getDerivation());
                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.INNER_PATHS.name,
                                                                                  lineageRelationshipProperties.getInnerPaths());

                        if (properties instanceof DataLineageRelationshipProperties dataLineageRelationshipProperties)
                        {
                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.ONE_WAY.name,
                                                                                  dataLineageRelationshipProperties.getOneWay());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.INTEGRATION_STYLE.name,
                                                                                 dataLineageRelationshipProperties.getIntegrationStyle());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PROTOCOL.name,
                                                                                 dataLineageRelationshipProperties.getProtocol());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.FREQUENCY.name,
                                                                                 dataLineageRelationshipProperties.getFrequency());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DATA_EXCHANGED.name,
                                                                                 dataLineageRelationshipProperties.getDataExchanged());

                            if (properties instanceof DataFlowProperties dataFlowProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMULA.name,
                                                                                     dataFlowProperties.getFormula());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMULA_TYPE.name,
                                                                                     dataFlowProperties.getFormulaType());
                            }
                            else if (properties instanceof ProcessCallProperties processCallProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMULA.name,
                                                                                     processCallProperties.getFormula());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMULA_TYPE.name,
                                                                                     processCallProperties.getFormulaType());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LINE_NUMBER.name,
                                                                                     processCallProperties.getLineNumber());
                            }
                            else if (properties instanceof LineageBoundaryProperties lineageBoundaryProperties)
                            {
                                elementProperties = propertyHelper.addIntMapProperty(elementProperties,
                                                                                     OpenMetadataProperty.HOPS.name,
                                                                                     lineageBoundaryProperties.getHops());
                            }
                        }
                        else if (properties instanceof ControlFlowProperties controlFlowProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.GUARD.name,
                                                                                 controlFlowProperties.getGuard());
                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.MANDATORY_GUARD.name,
                                                                                  controlFlowProperties.getMandatoryGuard());
                        }
                        else if (properties instanceof DataMappingProperties dataMappingProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.FORMULA.name,
                                                                                 dataMappingProperties.getFormula());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.FORMULA_TYPE.name,
                                                                                 dataMappingProperties.getFormulaType());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY_ID.name,
                                                                                 dataMappingProperties.getQueryId());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY.name,
                                                                                 dataMappingProperties.getQuery());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY_TYPE.name,
                                                                                 dataMappingProperties.getQueryType());
                        }
                        else if (properties instanceof DataSetContentProperties dataSetContentProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY_ID.name,
                                                                                 dataSetContentProperties.getQueryId());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY.name,
                                                                                 dataSetContentProperties.getQuery());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY_TYPE.name,
                                                                                 dataSetContentProperties.getQueryType());
                        }
                        else if (properties instanceof DerivedSchemaTypeQueryTargetProperties derivedSchemaTypeQueryTargetProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY_ID.name,
                                                                                 derivedSchemaTypeQueryTargetProperties.getQueryId());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY.name,
                                                                                 derivedSchemaTypeQueryTargetProperties.getQuery());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.QUERY_TYPE.name,
                                                                                 derivedSchemaTypeQueryTargetProperties.getQueryType());
                        }
                    }
                    else if (properties instanceof ExceptionProperties exceptionProperties)
                    {
                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                OpenMetadataProperty.AFFECTED_CLASSIFICATIONS.name,
                                                                                exceptionProperties.getAffectedClassifications());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.AFFECTED_ELEMENTS.name,
                                                                                  exceptionProperties.getAffectedElements());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.AFFECTED_RELATIONSHIPS.name,
                                                                                  exceptionProperties.getAffectedRelationships());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.LAST_REVIEW_TIME.name,
                                                                           exceptionProperties.getLastReviewTime());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.REVIEW_DATE.name,
                                                                           exceptionProperties.getReviewDate());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONDITIONS.name,
                                                                             exceptionProperties.getConditions());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.STEWARD.name,
                                                                             exceptionProperties.getSteward());
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                             exceptionProperties.getStewardTypeName());
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                             exceptionProperties.getStewardPropertyName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.NOTES.name,
                                                                             exceptionProperties.getNotes());
                    }
                    else if (properties instanceof CertificationProperties certificationProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CERTIFICATE_ID.name,
                                                                             certificationProperties.getCertificateId());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.COVERAGE_START.name,
                                                                           certificationProperties.getCoverageStart());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.COVERAGE_END.name,
                                                                           certificationProperties.getCoverageEnd());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONDITIONS.name,
                                                                             certificationProperties.getConditions());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CERTIFIED_BY.name,
                                                                             certificationProperties.getCertifiedBy());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CERTIFIED_BY_TYPE_NAME.name,
                                                                             certificationProperties.getCertifiedByTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CERTIFIED_BY_PROPERTY_NAME.name,
                                                                             certificationProperties.getCertifiedByPropertyName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CUSTODIAN.name,
                                                                             certificationProperties.getCustodian());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CUSTODIAN_TYPE_NAME.name,
                                                                             certificationProperties.getCustodianTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CUSTODIAN_PROPERTY_NAME.name,
                                                                             certificationProperties.getCustodianPropertyName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.RECIPIENT.name,
                                                                             certificationProperties.getRecipient());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.RECIPIENT_TYPE_NAME.name,
                                                                             certificationProperties.getRecipientTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.RECIPIENT_PROPERTY_NAME.name,
                                                                             certificationProperties.getRecipientPropertyName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.NOTES.name,
                                                                             certificationProperties.getNotes());
                    }
                    else if (properties instanceof LicenseProperties licenseProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSE_ID.name,
                                                                             licenseProperties.getLicenseId());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.COVERAGE_START.name,
                                                                           licenseProperties.getCoverageStart());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.COVERAGE_END.name,
                                                                           licenseProperties.getCoverageEnd());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONDITIONS.name,
                                                                             licenseProperties.getConditions());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSED_BY.name,
                                                                             licenseProperties.getLicensedBy());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSED_BY_TYPE_NAME.name,
                                                                             licenseProperties.getLicensedByTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSED_BY_PROPERTY_NAME.name,
                                                                             licenseProperties.getLicensedByPropertyName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CUSTODIAN.name,
                                                                             licenseProperties.getCustodian());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CUSTODIAN_TYPE_NAME.name,
                                                                             licenseProperties.getCustodianTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CUSTODIAN_PROPERTY_NAME.name,
                                                                             licenseProperties.getCustodianPropertyName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSEE.name,
                                                                             licenseProperties.getLicensee());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSEE_TYPE_NAME.name,
                                                                             licenseProperties.getLicenseeTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.LICENSEE_PROPERTY_NAME.name,
                                                                             licenseProperties.getLicenseePropertyName());

                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                OpenMetadataProperty.ENTITLEMENTS.name,
                                                                                licenseProperties.getEntitlements());

                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                OpenMetadataProperty.RESTRICTIONS.name,
                                                                                licenseProperties.getRestrictions());

                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                OpenMetadataProperty.OBLIGATIONS.name,
                                                                                licenseProperties.getObligations());

                        return propertyHelper.addStringProperty(elementProperties,
                                                                OpenMetadataProperty.NOTES.name,
                                                                licenseProperties.getNotes());
                    }
                }
                else if (properties instanceof AnnotationMatchProperties annotationMatchProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.METHOD.name,
                                                                         annotationMatchProperties.getMethod());

                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.THRESHOLD.name,
                                                                      annotationMatchProperties.getThreshold());
                }
                else if (properties instanceof ContextEventImpactProperties contextEventImpactProperties)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.SEVERITY_LEVEL.name,
                                                                      contextEventImpactProperties.getSeverityLevel());
                }
                else if (properties instanceof DataValueAssignmentProperties dataValueAssignmentProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.METHOD.name,
                                                                         dataValueAssignmentProperties.getMethod());

                    if (dataValueAssignmentProperties.getAssignmentStatus() != null)
                    {
                        elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                           OpenMetadataProperty.ASSIGNMENT_STATUS.name,
                                                                           DataValueAssignmentStatus.getOpenTypeName(),
                                                                           dataValueAssignmentProperties.getAssignmentStatus().name());
                    }

                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      dataValueAssignmentProperties.getConfidence());

                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.THRESHOLD.name,
                                                                      dataValueAssignmentProperties.getThreshold());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD.name,
                                                                         dataValueAssignmentProperties.getSteward());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                         dataValueAssignmentProperties.getStewardTypeName());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                         dataValueAssignmentProperties.getStewardPropertyName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.SOURCE.name,
                                                                         dataValueAssignmentProperties.getSource());
                }
                else if (properties instanceof NotificationSubscriberProperties notificationSubscriberProperties)
                {
                    if (notificationSubscriberProperties.getActivityStatus() != null)
                    {
                        elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                           OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                           ActivityStatus.getOpenTypeName(),
                                                                           notificationSubscriberProperties.getActivityStatus().name());
                    }

                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                              OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                              notificationSubscriberProperties.getZoneMembership());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                         notificationSubscriberProperties.getISCQualifiedName());

                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                       OpenMetadataProperty.LAST_NOTIFICATION.name,
                                                                       notificationSubscriberProperties.getLastNotification());
                }
                else if (properties instanceof ReferenceableFacetProperties referenceableFacetProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.SOURCE.name,
                                                                         referenceableFacetProperties.getSource());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LABEL.name,
                                                                         referenceableFacetProperties.getLabel());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESCRIPTION.name,
                                                                         referenceableFacetProperties.getDescription());
                }
                else if (properties instanceof OutcomeProperties outcomeProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.IMPORTANCE.name,
                                                                         outcomeProperties.getImportance());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DISPOSITION.name,
                                                                         outcomeProperties.getDisposition());
                }
                else if (properties instanceof AssessmentProperties assessmentProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.ASSESSOR.name,
                                                                         assessmentProperties.getAssessor());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.ASSESSOR_TYPE_NAME.name,
                                                                         assessmentProperties.getAssessorTypeName());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.ASSESSOR_PROPERTY_NAME.name,
                                                                         assessmentProperties.getAssessorPropertyName());
                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                       OpenMetadataProperty.ASSESSMENT_TIME.name,
                                                                       assessmentProperties.getAssessmentTime());
                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                       OpenMetadataProperty.EXPIRY_TIME.name,
                                                                       assessmentProperties.getExpiryTime());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.NOTES.name,
                                                                         assessmentProperties.getNotes());
                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                            OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                            assessmentProperties.getAdditionalProperties());
                }
                else if (properties instanceof ProcessingVariableProperties processingVariableProperties)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.POSITION.name,
                                                                      processingVariableProperties.getPosition());
                }
                else if (properties instanceof EmbeddedDataValueProperties embeddedDataValueProperties)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.POSITION.name,
                                                                      embeddedDataValueProperties.getPosition());
                }
                else if (properties instanceof SupportedVariableTypeProperties supportedVariableTypeProperties)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.POSITION.name,
                                                                      supportedVariableTypeProperties.getPosition());
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.MIN_CARDINALITY.name,
                                                                      supportedVariableTypeProperties.getMinCardinality());
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.MAX_CARDINALITY.name,
                                                                      supportedVariableTypeProperties.getMaxCardinality());
                }
                else if (properties instanceof AllowedPathSegmentProperties allowedPathSegmentProperties)
                {
                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                          OpenMetadataProperty.MULTIPLE.name,
                                                                          allowedPathSegmentProperties.getMultiple());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.BASIS.name,
                                                                         allowedPathSegmentProperties.getBasis());
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      allowedPathSegmentProperties.getConfidence());
                }
                else if (properties instanceof RequiredPathSegmentProperties requiredPathSegmentProperties)
                {
                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                              OpenMetadataProperty.FOR_EACH_TOKENS.name,
                                                                              requiredPathSegmentProperties.getForEachTokens());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.WHEN_PRESENT.name,
                                                                         requiredPathSegmentProperties.getWhenPresent());
                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                              OpenMetadataProperty.WHEN_ABSENT.name,
                                                                              requiredPathSegmentProperties.getWhenAbsent());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.CATEGORY.name,
                                                                         requiredPathSegmentProperties.getCategory());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.BASIS.name,
                                                                         requiredPathSegmentProperties.getBasis());
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      requiredPathSegmentProperties.getConfidence());
                }
                else if (properties instanceof UncheckedPathSegmentProperties uncheckedPathSegmentProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.BASIS.name,
                                                                         uncheckedPathSegmentProperties.getBasis());
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      uncheckedPathSegmentProperties.getConfidence());
                }
                else if (properties instanceof PathSegmentTokenProperties pathSegmentTokenProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.TOKEN_NAME.name,
                                                                         pathSegmentTokenProperties.getTokenName());
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.POSITION.name,
                                                                      pathSegmentTokenProperties.getPosition());
                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                          OpenMetadataProperty.RECORD_VALUE.name,
                                                                          pathSegmentTokenProperties.getRecordValue());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                            OpenMetadataProperty.TOKEN_KEY.name,
                            pathSegmentTokenProperties.getTokenKey());
                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                            OpenMetadataProperty.OPTIONAL.name,
                            pathSegmentTokenProperties.getOptional());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                            OpenMetadataProperty.WHEN_TOKEN_NAME.name,
                            pathSegmentTokenProperties.getWhenTokenName());
                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                            OpenMetadataProperty.WHEN_VALUES.name,
                            pathSegmentTokenProperties.getWhenValues());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                            OpenMetadataProperty.REQUIRED_WHEN_TOKEN_NAME.name,
                            pathSegmentTokenProperties.getRequiredWhenTokenName());
                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                            OpenMetadataProperty.REQUIRED_WHEN_VALUES.name,
                            pathSegmentTokenProperties.getRequiredWhenValues());
                }
                else if (properties instanceof ReportRunOfProperties reportRunOfProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.RESULT_STATE.name,
                                                                         reportRunOfProperties.getResultState());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.RESULT_STATE_REASON.name,
                                                                         reportRunOfProperties.getResultStateReason());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.RESULT_LOCATION.name,
                                                                         reportRunOfProperties.getResultLocation());
                }
                else if (properties instanceof ControlApplicabilityProperties controlApplicabilityProperties)
                {
                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                          OpenMetadataProperty.IS_APPLICABLE.name,
                                                                          controlApplicabilityProperties.getIsApplicable());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.JUSTIFICATION.name,
                                                                         controlApplicabilityProperties.getJustification());
                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                              OpenMetadataProperty.INCLUSION_REASONS.name,
                                                                              controlApplicabilityProperties.getInclusionReasons());

                    if (controlApplicabilityProperties.getImplementationStatus() != null)
                    {
                        elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                           OpenMetadataProperty.IMPLEMENTATION_STATUS.name,
                                                                           ControlImplementationStatus.getOpenTypeName(),
                                                                           controlApplicabilityProperties.getImplementationStatus().name());
                    }

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.IMPLEMENTATION_DESCRIPTION.name,
                                                                         controlApplicabilityProperties.getImplementationDescription());
                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                       OpenMetadataProperty.REVIEW_DATE.name,
                                                                       controlApplicabilityProperties.getReviewDate());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LABEL.name,
                                                                         controlApplicabilityProperties.getLabel());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESCRIPTION.name,
                                                                         controlApplicabilityProperties.getDescription());
                }
                else if (properties instanceof RegulatorProperties regulatorProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.SCOPE.name,
                                                                         regulatorProperties.getScope());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LABEL.name,
                                                                         regulatorProperties.getLabel());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESCRIPTION.name,
                                                                         regulatorProperties.getDescription());
                }
                else if (properties instanceof RelatedContextEventProperties relatedContextEventProperties)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                                                      relatedContextEventProperties.getStatusIdentifier());

                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      relatedContextEventProperties.getConfidence());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD.name,
                                                                         relatedContextEventProperties.getSteward());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                         relatedContextEventProperties.getStewardTypeName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                         relatedContextEventProperties.getStewardPropertyName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.SOURCE.name,
                                                                         relatedContextEventProperties.getSource());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.NOTES.name,
                                                                         relatedContextEventProperties.getNotes());
                }
                else if (properties instanceof SolutionLinkingWireProperties solutionLinkingWireProperties)
                {
                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                              OpenMetadataProperty.ISC_QUALIFIED_NAMES.name,
                                                                              solutionLinkingWireProperties.getISCQualifiedNames());
                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                          OpenMetadataProperty.ONE_WAY.name,
                                                                          solutionLinkingWireProperties.getOneWay());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.INTEGRATION_STYLE.name,
                                                                         solutionLinkingWireProperties.getIntegrationStyle());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.PROTOCOL.name,
                                                                         solutionLinkingWireProperties.getProtocol());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.FREQUENCY.name,
                                                                         solutionLinkingWireProperties.getFrequency());
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DATA_EXCHANGED.name,
                                                                         solutionLinkingWireProperties.getDataExchanged());
                }
                else if (properties instanceof GlossaryTermRelationshipProperties glossaryTermRelationshipProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.EXPRESSION.name,
                                                                         glossaryTermRelationshipProperties.getExpression());

                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      glossaryTermRelationshipProperties.getConfidence());

                    if (glossaryTermRelationshipProperties.getTermRelationshipStatus() != null)
                    {
                        elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                           OpenMetadataProperty.TERM_RELATIONSHIP_STATUS.name,
                                                                           TermRelationshipStatus.getOpenTypeName(),
                                                                           glossaryTermRelationshipProperties.getTermRelationshipStatus().name());
                    }

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD.name,
                                                                         glossaryTermRelationshipProperties.getSteward());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.SOURCE.name,
                                                                         glossaryTermRelationshipProperties.getSource());
                }
                else if (properties instanceof SemanticAssignmentProperties semanticAssignmentProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.EXPRESSION.name,
                                                                         semanticAssignmentProperties.getExpression());

                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.CONFIDENCE.name,
                                                                      semanticAssignmentProperties.getConfidence());

                    if (semanticAssignmentProperties.getTermAssignmentStatus() != null)
                    {
                        elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                           OpenMetadataProperty.TERM_ASSIGNMENT_STATUS.name,
                                                                           TermAssignmentStatus.getOpenTypeName(),
                                                                           semanticAssignmentProperties.getTermAssignmentStatus().name());
                    }

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD.name,
                                                                         semanticAssignmentProperties.getSteward());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                         semanticAssignmentProperties.getStewardTypeName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                         semanticAssignmentProperties.getStewardPropertyName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.SOURCE.name,
                                                                         semanticAssignmentProperties.getSource());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.NOTES.name,
                                                                         semanticAssignmentProperties.getNotes());
                }
            }
            else if (properties instanceof NetworkGatewayLinkProperties networkGatewayLinkProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DISPLAY_NAME.name,
                                                                     networkGatewayLinkProperties.getDisplayName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     networkGatewayLinkProperties.getDescription());

                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                          OpenMetadataProperty.INTERNAL_ENDPOINT_ADDRESSES.name,
                                                                          networkGatewayLinkProperties.getInternalEndpointAddresses());

                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                          OpenMetadataProperty.EXTERNAL_ENDPOINT_ADDRESSES.name,
                                                                          networkGatewayLinkProperties.getExternalEndpointAddresses());
            }
            else if (properties instanceof PartOfRelationshipProperties partOfRelationshipProperties)
            {
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.POSITION.name,
                                                                  partOfRelationshipProperties.getPosition());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MAX_CARDINALITY.name,
                                                                  partOfRelationshipProperties.getMaxCardinality());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MIN_CARDINALITY.name,
                                                                  partOfRelationshipProperties.getMinCardinality());

                if (partOfRelationshipProperties.getCoverageCategory() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.COVERAGE_CATEGORY.name,
                                                                       CoverageCategory.getOpenTypeName(),
                                                                       partOfRelationshipProperties.getCoverageCategory().name());
                }

                if (properties instanceof ConceptBeadAttributeLinkProperties conceptBeadAttributeLinkProperties)
                {
                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                          OpenMetadataProperty.UNIQUE_VALUES.name,
                                                                          conceptBeadAttributeLinkProperties.getUniqueValues());

                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                          OpenMetadataProperty.ORDERED_VALUES.name,
                                                                          conceptBeadAttributeLinkProperties.getOrderedValues());
                }
            }
            else if (properties instanceof RoledRelationshipProperties roledRelationshipProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ROLE.name,
                                                                     roledRelationshipProperties.getRole());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     roledRelationshipProperties.getDescription());

                if (properties instanceof ImplementedByProperties implementedByProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESIGN_STEP.name,
                                                                         implementedByProperties.getDesignStep());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.TRANSFORMATION.name,
                                                                         implementedByProperties.getTransformation());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                         implementedByProperties.getISCQualifiedName());
                }
            }
            else if (properties instanceof ActionTargetProperties actionTargetProperties)
            {
                if (actionTargetProperties.getActivityStatus() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                       ActivityStatus.getOpenTypeName(),
                                                                       actionTargetProperties.getActivityStatus().name());
                }

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                     actionTargetProperties.getActionTargetName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONNECTION_NAME.name,
                                                                     actionTargetProperties.getConnectionName());

                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.START_TIME.name,
                                                                   actionTargetProperties.getStartTime());

                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.COMPLETION_TIME.name,
                                                                   actionTargetProperties.getCompletionTime());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                 OpenMetadataProperty.COMPLETION_MESSAGE.name,
                                                                 actionTargetProperties.getCompletionMessage());
            }
            else if (properties instanceof AgreementActorProperties agreementActorProperties)
            {
                elementProperties =  propertyHelper.addStringProperty(elementProperties,
                                                                      OpenMetadataProperty.AGREEMENT_PARTY_NAME.name,
                                                                      agreementActorProperties.getAgreementPartyName());
            }
            else if (properties instanceof AgreementItemProperties agreementItemProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.AGREEMENT_ITEM_ID.name,
                                                                     agreementItemProperties.getAgreementItemId());
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.AGREEMENT_START.name,
                                                                   agreementItemProperties.getAgreementStart());
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.AGREEMENT_END.name,
                                                                   agreementItemProperties.getAgreementEnd());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ENTITLEMENTS.name,
                                                                        agreementItemProperties.getEntitlements());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.RESTRICTIONS.name,
                                                                        agreementItemProperties.getRestrictions());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.OBLIGATIONS.name,
                                                                        agreementItemProperties.getObligations());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.USAGE_MEASUREMENTS.name,
                                                                        agreementItemProperties.getUsageMeasurements());
            }
            else if (properties instanceof AssignmentScopeProperties assignmentScopeProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ASSIGNMENT_TYPE.name,
                                                                     assignmentScopeProperties.getAssignmentType());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     assignmentScopeProperties.getDescription());
            }
            else if (properties instanceof AssociatedSecurityListProperties associatedSecurityListProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.OPERATION_NAME.name,
                                                                     associatedSecurityListProperties.getOperationName());
            }
            else if (properties instanceof CapabilityAssetUseProperties capabilityAssetUseProperties)
            {
                if (capabilityAssetUseProperties.getUseType() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.USE_TYPE.name,
                                                                       CapabilityAssetUseType.getOpenTypeName(),
                                                                       capabilityAssetUseProperties.getUseType().name());
                }
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     capabilityAssetUseProperties.getDescription());
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                   OpenMetadataProperty.MINIMUM_INSTANCES.name,
                                                                   capabilityAssetUseProperties.getMinimumInstances());
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                   OpenMetadataProperty.MAXIMUM_INSTANCES.name,
                                                                   capabilityAssetUseProperties.getMaximumInstances());
            }
            else if (properties instanceof CatalogTargetProperties catalogTargetProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CATALOG_TARGET_NAME.name,
                                                                     catalogTargetProperties.getCatalogTargetName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.METADATA_COLLECTION_QUALIFIED_NAME.name,
                                                                     catalogTargetProperties.getMetadataCollectionQualifiedName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.METADATA_SOURCE_QUALIFIED_NAME.name,
                                                                     catalogTargetProperties.getMetadataSourceQualifiedName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONNECTION_NAME.name,
                                                                     catalogTargetProperties.getConnectionName());
                elementProperties = propertyHelper.addMapProperty(elementProperties,
                                                                  OpenMetadataProperty.CONFIGURATION_PROPERTIES.name,
                                                                  catalogTargetProperties.getConfigurationProperties());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.TEMPLATES.name,
                                                                        catalogTargetProperties.getTemplates());
                if (catalogTargetProperties.getPermittedSynchronization() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.PERMITTED_SYNCHRONIZATION.name,
                                                                       PermittedSynchronization.getOpenTypeName(),
                                                                       catalogTargetProperties.getPermittedSynchronization().name());
                }

                if (catalogTargetProperties.getDeleteMethod() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.DELETE_METHOD.name,
                                                                       DeleteMethod.getOpenTypeName(),
                                                                       catalogTargetProperties.getDeleteMethod().name());
                }

                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                          OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name,
                                                                          catalogTargetProperties.getDefaultZoneMembership());
            }
            else if (properties instanceof CitedDocumentLinkProperties citedDocumentLinkProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.REFERENCE_ID.name,
                                                                     citedDocumentLinkProperties.getReferenceId());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     citedDocumentLinkProperties.getDescription());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.PAGES.name,
                                                                     citedDocumentLinkProperties.getPages());
            }
            else if (properties instanceof CollectionMembershipProperties collectionMembershipProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.MEMBERSHIP_RATIONALE.name,
                                                                     collectionMembershipProperties.getMembershipRationale());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.MEMBERSHIP_TYPE.name,
                                                                     collectionMembershipProperties.getMembershipType());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.EXPRESSION.name,
                                                                     collectionMembershipProperties.getExpression());

                if (collectionMembershipProperties.getMembershipStatus() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.MEMBERSHIP_STATUS.name,
                                                                       CollectionMemberStatus.getOpenTypeName(),
                                                                       collectionMembershipProperties.getMembershipStatus().name());
                }

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.USER_DEFINED_STATUS.name,
                                                                     collectionMembershipProperties.getUserDefinedStatus());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.CONFIDENCE.name,
                                                                  collectionMembershipProperties.getConfidence());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD.name,
                                                                     collectionMembershipProperties.getSteward());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                     collectionMembershipProperties.getStewardTypeName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                     collectionMembershipProperties.getStewardPropertyName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SOURCE.name,
                                                                     collectionMembershipProperties.getSource());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.NOTES.name,
                                                                     collectionMembershipProperties.getNotes());
            }
            else if (properties instanceof ConceptBeadRelationshipEndProperties conceptBeadRelationshipEndProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ATTRIBUTE_NAME.name,
                                                                     conceptBeadRelationshipEndProperties.getAttributeName());

                if (conceptBeadRelationshipEndProperties.getDecoration() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.DECORATION.name,
                                                                       RelationshipDecoration.getOpenTypeName(),
                                                                       conceptBeadRelationshipEndProperties.getDecoration().name());
                }

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.POSITION.name,
                                                                  conceptBeadRelationshipEndProperties.getPosition());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MAX_CARDINALITY.name,
                                                                  conceptBeadRelationshipEndProperties.getMaxCardinality());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MIN_CARDINALITY.name,
                                                                  conceptBeadRelationshipEndProperties.getMinCardinality());

                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.UNIQUE_VALUES.name,
                                                                      conceptBeadRelationshipEndProperties.getUniqueValues());

                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.ORDERED_VALUES.name,
                                                                      conceptBeadRelationshipEndProperties.getOrderedValues());

                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.NAVIGABLE.name,
                                                                      conceptBeadRelationshipEndProperties.getNavigable());
            }
            else if (properties instanceof ContractLinkProperties contractLinkProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONTRACT_ID.name,
                                                                     contractLinkProperties.getContractId());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONTRACT_LIAISON.name,
                                                                     contractLinkProperties.getContractLiaison());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONTRACT_LIAISON_TYPE_NAME.name,
                                                                     contractLinkProperties.getContractLiaisonTypeName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONTRACT_LIAISON_PROPERTY_NAME.name,
                                                                     contractLinkProperties.getContractLiaisonPropertyName());
            }
            else if (properties instanceof CrowdSourcingContributionProperties crowdSourcingContributionProperties)
            {
                if (crowdSourcingContributionProperties.getRoleType() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.ROLE_TYPE.name,
                                                                       CrowdSourcingRole.getOpenTypeName(),
                                                                       crowdSourcingContributionProperties.getRoleType().name());
                }
            }
            else if (properties instanceof DeployedOnProperties deployedOnProperties)
            {
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                    OpenMetadataProperty.DEPLOYMENT_TIME.name,
                                                                    deployedOnProperties.getDeploymentTime());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER.name,
                                                                     deployedOnProperties.getDeployer());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER_TYPE_NAME.name,
                                                                     deployedOnProperties.getDeployerTypeName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER_PROPERTY_NAME.name,
                                                                     deployedOnProperties.getDeployerPropertyName());
            }
            else if (properties instanceof DigitalSubscriberProperties digitalSubscriberProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SUBSCRIBER_ID.name,
                                                                     digitalSubscriberProperties.getSubscriberId());
            }
            else if (properties instanceof EmbeddedConnectionProperties embeddedConnectionProperties)
            {
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.POSITION.name,
                                                                  embeddedConnectionProperties.getPosition());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DISPLAY_NAME.name,
                                                                     embeddedConnectionProperties.getDisplayName());

                elementProperties = propertyHelper.addMapProperty(elementProperties,
                                                                  OpenMetadataProperty.ARGUMENTS.name,
                                                                  embeddedConnectionProperties.getArguments());
            }
            else if (properties instanceof ExternalIdLinkProperties externalIdLinkProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.USAGE.name,
                                                                     externalIdLinkProperties.getUsage());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SOURCE.name,
                                                                     externalIdLinkProperties.getSource());

                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.LAST_SYNCHRONIZED.name,
                                                                   externalIdLinkProperties.getLastSynchronized());

                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.MAPPING_PROPERTIES.name,
                                                                        externalIdLinkProperties.getMappingProperties());

                if (externalIdLinkProperties.getPermittedSynchronization() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.PERMITTED_SYNCHRONIZATION.name,
                                                                       PermittedSynchronization.getOpenTypeName(),
                                                                       externalIdLinkProperties.getPermittedSynchronization().name());
                }
            }
            else if (properties instanceof ForeignKeyProperties foreignKeyProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DISPLAY_NAME.name,
                                                                     foreignKeyProperties.getDisplayName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     foreignKeyProperties.getDescription());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                     OpenMetadataProperty.CONFIDENCE.name,
                                                                     foreignKeyProperties.getConfidence());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD.name,
                                                                     foreignKeyProperties.getSteward());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SOURCE.name,
                                                                     foreignKeyProperties.getSource());

            }
            else if (properties instanceof GovernanceActionExecutorProperties governanceActionExecutorProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.REQUEST_TYPE.name,
                                                                     governanceActionExecutorProperties.getRequestType());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                     OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                     governanceActionExecutorProperties.getRequestParameters());
                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                          OpenMetadataProperty.REQUEST_PARAMETER_FILTER.name,
                                                                          governanceActionExecutorProperties.getRequestParameterFilter());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.REQUEST_PARAMETER_MAP.name,
                                                                        governanceActionExecutorProperties.getRequestParameterMap());
                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                          OpenMetadataProperty.ACTION_TARGET_FILTER.name,
                                                                          governanceActionExecutorProperties.getActionTargetFilter());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ACTION_TARGET_MAP.name,
                                                                        governanceActionExecutorProperties.getActionTargetMap());
            }
            else if (properties instanceof GovernanceActionProcessFlowProperties governanceActionProcessFlowProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.GUARD.name,
                                                                     governanceActionProcessFlowProperties.getGuard());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                        governanceActionProcessFlowProperties.getRequestParameters());
            }
            else if (properties instanceof GovernanceResultsProperties governanceResultsProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.QUERY.name,
                                                                     governanceResultsProperties.getQuery());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.QUERY_TYPE.name,
                                                                     governanceResultsProperties.getQueryType());
            }
            else if (properties instanceof GraphEdgeLinkProperties graphEdgeLinkProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.LINK_TYPE_NAME.name,
                                                                     graphEdgeLinkProperties.getLinkTypeName());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.RELATIONSHIP_END.name,
                                                                  graphEdgeLinkProperties.getRelationshipEnd());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.RELATIONSHIP_END_NAME.name,
                                                                     graphEdgeLinkProperties.getRelationshipEndName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     graphEdgeLinkProperties.getDescription());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MAX_CARDINALITY.name,
                                                                  graphEdgeLinkProperties.getMaxCardinality());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MIN_CARDINALITY.name,
                                                                  graphEdgeLinkProperties.getMinCardinality());

                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                        graphEdgeLinkProperties.getAdditionalProperties());
            }
            else if (properties instanceof HostClusterMemberProperties hostClusterMemberProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.MEMBER_ROLE.name,
                                                                     hostClusterMemberProperties.getMemberRole());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                        hostClusterMemberProperties.getAdditionalProperties());
            }
            else if (properties instanceof ImpactedResourceProperties impactedResourceProperties)
            {
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.SEVERITY_LEVEL.name,
                                                                  impactedResourceProperties.getSeverityLevel());
            }
            else if (properties instanceof LinkedDataFieldProperties linkedDataFieldProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.RELATIONSHIP_TYPE_NAME.name,
                                                                     linkedDataFieldProperties.getRelationshipTypeName());
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.RELATIONSHIP_END.name,
                                                                  linkedDataFieldProperties.getRelationshipEnd());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DISPLAY_NAME.name,
                                                                     linkedDataFieldProperties.getDisplayName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     linkedDataFieldProperties.getDescription());
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MIN_CARDINALITY.name,
                                                                  linkedDataFieldProperties.getMinCardinality());
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.MAX_CARDINALITY.name,
                                                                  linkedDataFieldProperties.getMaxCardinality());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                        linkedDataFieldProperties.getAdditionalProperties());
            }
            else if (properties instanceof LinkedExternalSchemaTypeProperties linkedExternalSchemaTypeProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.COMPOSITION_RELATIONSHIP_TYPE.name,
                                                                     linkedExternalSchemaTypeProperties.getCompositionRelationshipType());
            }
            else if (properties instanceof MediaReferenceProperties mediaReferenceProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.MEDIA_ID.name,
                                                                     mediaReferenceProperties.getMediaId());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     mediaReferenceProperties.getDescription());

                if (mediaReferenceProperties.getMediaUsage() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.MEDIA_USAGE.name,
                                                                       MediaUsage.getOpenTypeName(),
                                                                       mediaReferenceProperties.getMediaUsage().name());
                }

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.MEDIA_USAGE_OTHER_ID.name,
                                                                     mediaReferenceProperties.getMediaUsageOtherId());
            }
            else if (properties instanceof MetadataCohortPeerProperties metadataCohortPeerProperties)
            {
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.REGISTRATION_DATE.name,
                                                                   metadataCohortPeerProperties.getRegistrationDate());
            }
            else if (properties instanceof NextGovernanceActionProcessStepProperties nextGovernanceActionProcessStepProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.GUARD.name,
                                                                     nextGovernanceActionProcessStepProperties.getGuard());
                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.MANDATORY_GUARD.name,
                                                                      nextGovernanceActionProcessStepProperties.getMandatoryGuard());
            }
            else if (properties instanceof OperatingPlatformUseProperties operatingPlatformUseProperties)
            {
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                    OpenMetadataProperty.INSTALL_TIME.name,
                                                                    operatingPlatformUseProperties.getInstallTime());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER.name,
                                                                     operatingPlatformUseProperties.getDeployer());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER_TYPE_NAME.name,
                                                                     operatingPlatformUseProperties.getDeployerTypeName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER_PROPERTY_NAME.name,
                                                                     operatingPlatformUseProperties.getDeployerPropertyName());
            }
            else if (properties instanceof PeerDuplicateLinkProperties peerDuplicateLinkProperties)
            {
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                                                  peerDuplicateLinkProperties.getStatusIdentifier());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD.name,
                                                                     peerDuplicateLinkProperties.getSteward());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                     peerDuplicateLinkProperties.getStewardPropertyName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                     peerDuplicateLinkProperties.getStewardTypeName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SOURCE.name,
                                                                     peerDuplicateLinkProperties.getSource());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.NOTES.name,
                                                                     peerDuplicateLinkProperties.getNotes());

                if (peerDuplicateLinkProperties.getContentMatch() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.CONTENT_MATCH.name,
                                                                       ContentMatch.getOpenTypeName(),
                                                                       peerDuplicateLinkProperties.getContentMatch().name());
                }

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.LIKELY_SOURCE_GUID.name,
                                                                     peerDuplicateLinkProperties.getLikelySourceGUID());

                if (peerDuplicateLinkProperties.getMembersMatched() != null)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.MEMBERS_MATCHED.name,
                                                                      peerDuplicateLinkProperties.getMembersMatched());
                }

                if (peerDuplicateLinkProperties.getMembersDiffering() != null)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.MEMBERS_DIFFERING.name,
                                                                      peerDuplicateLinkProperties.getMembersDiffering());
                }

                if (peerDuplicateLinkProperties.getMembersOnlyAtEnd1() != null)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.MEMBERS_ONLY_AT_END1.name,
                                                                      peerDuplicateLinkProperties.getMembersOnlyAtEnd1());
                }

                if (peerDuplicateLinkProperties.getMembersOnlyAtEnd2() != null)
                {
                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                      OpenMetadataProperty.MEMBERS_ONLY_AT_END2.name,
                                                                      peerDuplicateLinkProperties.getMembersOnlyAtEnd2());
                }
            }
            else if (properties instanceof PersonRoleAppointmentProperties personRoleAppointmentProperties)
            {
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.EXPECTED_TIME_ALLOCATION_PERCENT.name,
                                                                  personRoleAppointmentProperties.getExpectedTimeAllocationPercent());
            }
            else if (properties instanceof ProcessHierarchyProperties processHierarchyProperties)
            {
                if (processHierarchyProperties.getContainmentType() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.CONTAINMENT_TYPE.name,
                                                                       ProcessContainmentType.getOpenTypeName(),
                                                                       processHierarchyProperties.getContainmentType().name());
                }
            }
            else if (properties instanceof ProfileIdentityProperties profileIdentityProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ROLE_TYPE_NAME.name,
                                                                     profileIdentityProperties.getRoleTypeName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ROLE_GUID.name,
                                                                     profileIdentityProperties.getRoleGUID());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     profileIdentityProperties.getDescription());
            }
            else if (properties instanceof ReferenceValueAssignmentProperties referenceValueAssignmentProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                  OpenMetadataProperty.ATTRIBUTE_NAME.name,
                                                                  referenceValueAssignmentProperties.getAttributeName());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.CONFIDENCE.name,
                                                                  referenceValueAssignmentProperties.getConfidence());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD.name,
                                                                     referenceValueAssignmentProperties.getSteward());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                     referenceValueAssignmentProperties.getStewardTypeName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                     referenceValueAssignmentProperties.getStewardPropertyName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.NOTES.name,
                                                                     referenceValueAssignmentProperties.getNotes());
            }
            else if (properties instanceof RegisteredIntegrationConnectorProperties registeredIntegrationConnectorProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONNECTOR_NAME.name,
                                                                     registeredIntegrationConnectorProperties.getConnectorName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.CONNECTOR_USER_ID.name,
                                                                     registeredIntegrationConnectorProperties.getConnectorUserId());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.METADATA_COLLECTION_QUALIFIED_NAME.name,
                                                                     registeredIntegrationConnectorProperties.getMetadataCollectionQualifiedName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.METADATA_SOURCE_QUALIFIED_NAME.name,
                                                                     registeredIntegrationConnectorProperties.getMetadataSourceQualifiedName());
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.START_DATE.name,
                                                                   registeredIntegrationConnectorProperties.getStartDate());
                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                   OpenMetadataProperty.REFRESH_TIME_INTERVAL.name,
                                                                   registeredIntegrationConnectorProperties.getRefreshTimeInterval());
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                   OpenMetadataProperty.CONNECTOR_SHUTDOWN_DATE.name,
                                                                   registeredIntegrationConnectorProperties.getConnectorShutdownDate());
                if (registeredIntegrationConnectorProperties.getPermittedSynchronization() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.PERMITTED_SYNCHRONIZATION.name,
                                                                       PermittedSynchronization.getOpenTypeName(),
                                                                       registeredIntegrationConnectorProperties.getPermittedSynchronization().name());
                }
                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                     OpenMetadataProperty.GENERATE_CONNECTOR_ACTIVITY_REPORT.name,
                                                                     registeredIntegrationConnectorProperties.getGenerateConnectorActivityReports());
            }
            else if (properties instanceof RequestForActionTargetProperties requestForActionTargetProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                     requestForActionTargetProperties.getActionTargetName());
            }
            else if (properties instanceof ResourceListProperties resourceListProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.RESOURCE_USE.name,
                                                                     resourceListProperties.getResourceUse());
                if (resourceListProperties.getLabel() != null)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LABEL.name,
                                                                         resourceListProperties.getLabel());
                }
                else
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LABEL.name,
                                                                         resourceListProperties.getResourceUse());
                }

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DESCRIPTION.name,
                                                                     resourceListProperties.getDescription());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                        resourceListProperties.getAdditionalProperties());
            }
            else if (properties instanceof SampleDataProperties sampleDataProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SAMPLING_METHOD.name,
                                                                     sampleDataProperties.getSamplingMethod());
            }
            else if (properties instanceof SourcedFromProperties sourcedFromProperties)
            {
                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                   OpenMetadataProperty.SOURCE_VERSION_NUMBER.name,
                                                                   sourcedFromProperties.getSourceVersionNumber());
            }
            else if (properties instanceof SpecificationPropertyAssignmentProperties specificationPropertyAssignmentProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.PROPERTY_NAME.name,
                                                                     specificationPropertyAssignmentProperties.getPropertyName());
            }
            else if (properties instanceof SupportingDefinitionProperties supportingDefinitionProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.RATIONALE.name,
                                                                     supportingDefinitionProperties.getRationale());
            }
            else if (properties instanceof SupportedGovernanceServiceProperties supportedGovernanceServiceProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.REQUEST_TYPE.name,
                                                                     supportedGovernanceServiceProperties.getRequestType());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SERVICE_REQUEST_TYPE.name,
                                                                     supportedGovernanceServiceProperties.getServiceRequestType());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                        supportedGovernanceServiceProperties.getRequestParameters());
                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.GENERATE_CONNECTOR_ACTIVITY_REPORT.name,
                                                                      supportedGovernanceServiceProperties.getGenerateConnectorActivityReports());

                if (supportedGovernanceServiceProperties.getDeleteMethod() != null)
                {
                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                       OpenMetadataProperty.DELETE_METHOD.name,
                                                                       DeleteMethod.getOpenTypeName(),
                                                                       supportedGovernanceServiceProperties.getDeleteMethod().name());
                }
            }
            else if (properties instanceof SupportedSoftwareCapabilityProperties supportedSoftwareCapabilityProperties)
            {
                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                    OpenMetadataProperty.DEPLOYMENT_TIME.name,
                                                                    supportedSoftwareCapabilityProperties.getDeploymentTime());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER.name,
                                                                     supportedSoftwareCapabilityProperties.getDeployer());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER_TYPE_NAME.name,
                                                                     supportedSoftwareCapabilityProperties.getDeployerTypeName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.DEPLOYER_PROPERTY_NAME.name,
                                                                     supportedSoftwareCapabilityProperties.getDeployerPropertyName());
            }
            else if (properties instanceof TargetForGovernanceActionProperties targetForGovernanceActionProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                     targetForGovernanceActionProperties.getActionTargetName());
            }
            else if (properties instanceof TeamRoleAppointmentProperties teamRoleAppointmentProperties)
            {
                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.EXPECTED_TIME_ALLOCATION_PERCENT.name,
                                                                  teamRoleAppointmentProperties.getExpectedTimeAllocationPercent());
            }
            else if (properties instanceof TeamStructureProperties teamStructureProperties)
            {
                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.DELEGATION_ESCALATION.name,
                                                                      teamStructureProperties.getDelegationEscalationAuthority());
            }
            else if (properties instanceof ValidValueAssociationProperties validValueAssociationProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ASSOCIATION_NAME.name,
                                                                     validValueAssociationProperties.getAssociationName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ASSOCIATION_TYPE.name,
                                                                     validValueAssociationProperties.getAssociationType());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                        validValueAssociationProperties.getAdditionalProperties());
            }
            else if (properties instanceof ValidValuesAssignmentProperties validValuesAssignmentProperties)
            {
                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.STRICT_REQUIREMENT.name,
                                                                      validValuesAssignmentProperties.getStrictRequirement());
            }
            else if (properties instanceof ValidValuesImplementationProperties validValuesImplementationProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.SYMBOLIC_NAME.name,
                                                                     validValuesImplementationProperties.getSymbolicName());
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.IMPLEMENTATION_VALUE.name,
                                                                     validValuesImplementationProperties.getImplementationValue());
                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                        OpenMetadataProperty.ADDITIONAL_VALUES.name,
                                                                        validValuesImplementationProperties.getAdditionalValues());
            }
            else if (properties instanceof ValidValuesMappingProperties validValuesMappingProperties)
            {
                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.ASSOCIATION_DESCRIPTION.name,
                                                                     validValuesMappingProperties.getAssociationDescription());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.CONFIDENCE.name,
                                                                  validValuesMappingProperties.getConfidence());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD.name,
                                                                     validValuesMappingProperties.getSteward());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_TYPE_NAME.name,
                                                                     validValuesMappingProperties.getStewardTypeName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.STEWARD_PROPERTY_NAME.name,
                                                                     validValuesMappingProperties.getStewardPropertyName());

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.NOTES.name,
                                                                     validValuesMappingProperties.getNotes());
            }
            else if (properties instanceof ValidValueMemberProperties validValueMemberProperties)
            {
                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                      OpenMetadataProperty.IS_DEFAULT_VALUE.name,
                                                                      validValueMemberProperties.getIsDefaultValue());

                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                  OpenMetadataProperty.ORDINAL.name,
                                                                  validValueMemberProperties.getOrdinal());
            }

            elementProperties = propertyHelper.addPropertyMap(elementProperties,
                                                              relationshipBeanProperties.getExtendedProperties());
        }

        return elementProperties;
    }
}
