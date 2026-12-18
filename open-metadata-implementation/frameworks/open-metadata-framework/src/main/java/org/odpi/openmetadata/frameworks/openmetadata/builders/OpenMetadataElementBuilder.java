/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.builders;

import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.DecisionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.DataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.LiteralDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.enums.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.RunnableSoftwareComponentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.GovernanceRoleProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.databases.DatabaseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.ITInfrastructureProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.implementations.ImplementationSnippetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.OperatingPlatformProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.StorageVolumeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.metadatarepositories.MetadataCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.DeployedSoftwareComponentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.PortProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.IntegrationConnectorProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.topics.TopicProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.CollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ResultsSetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.WorkingSetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.communities.CommunityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectorTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.EndpointProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.ContextEventProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designmodels.DesignModelElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designpatterns.DesignPatternProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AgreementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.BusinessCapabilityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.DigitalProductProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.DigitalSubscriptionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalidentifiers.ExternalIdProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.CitedDocumentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.ExternalReferenceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.RelatedMediaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.feedback.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.glossaries.GlossaryProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.glossaries.GlossaryTermProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.GovernanceActionProcessStepProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.GovernanceActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.GovernanceActionTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.informationsupplychains.InformationSupplyChainProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.projects.ProjectProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.propertyfacets.PropertyFacetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.display.DisplayDataContainerProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.display.DisplayDataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.apis.APIOperationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.apis.APIParameterListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.apis.APIParameterProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.solutions.SolutionComponentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.solutions.SolutionPortProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.translations.TranslationDetailProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.validvalues.ValidValueDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.search.BasicOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

public class OpenMetadataElementBuilder
{
    protected final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Convert the properties bean into a new element properties bean, including the effectivity dates.
     * The properties bean is first checked for unrecognized properties.
     *
     * @param properties properties bean
     * @param options options from the caller that control whether unrecognized properties are rejected (default) or ignored
     * @return new element properties
     * @throws InvalidParameterException the properties bean includes unrecognized properties and strict property validation is requested
     */
    public NewElementProperties getNewElementProperties(EntityProperties properties,
                                                        BasicOptions options) throws InvalidParameterException
    {
        final String methodName = "getNewElementProperties";

        if (properties != null)
        {
            UnrecognizedPropertiesValidator.validate(properties, properties.getUnrecognizedProperties(), options, OpenMetadataElementBuilder.class.getName(), methodName);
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
    public ElementProperties getElementProperties(EntityProperties properties,
                                                  BasicOptions options) throws InvalidParameterException
    {
        final String methodName = "getElementProperties";

        if (properties != null)
        {
            UnrecognizedPropertiesValidator.validate(properties, properties.getUnrecognizedProperties(), options, OpenMetadataElementBuilder.class.getName(), methodName);
        }

        return this.getElementProperties(properties);
    }


    /**
     * Convert the properties beans into Element properties beans.  This is a bit fiddly in order to ensure the
     * effectivity dates are properly included for each classification.
     *
     * @param openMetadataRootProperties properties bean
     * @return new element properties
     */
    public NewElementProperties getNewElementProperties(EntityProperties openMetadataRootProperties)
    {
        if (openMetadataRootProperties != null)
        {
            NewElementProperties newElementProperties = new NewElementProperties(this.getElementProperties(openMetadataRootProperties));

            newElementProperties.setEffectiveFrom(openMetadataRootProperties.getEffectiveFrom());
            newElementProperties.setEffectiveTo(openMetadataRootProperties.getEffectiveTo());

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
    public ElementProperties getElementProperties(EntityProperties properties)
    {
        if (properties != null)
        {
            ElementProperties elementProperties = null;

            if (properties instanceof EntityElementProperties rootElementProperties)
            {
                elementProperties = new ElementProperties();

                elementProperties.setPropertyValueMap(rootElementProperties.getPropertyValueMap());
            }
            else if (properties instanceof OpenMetadataRootProperties openMetadataRootProperties)
            {
                if (properties instanceof LikeProperties likeProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.EMOJI.name,
                                                                         likeProperties.getEmoji());
                }
                else if (properties instanceof RatingProperties ratingProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.REVIEW.name,
                                                                         ratingProperties.getReview());

                    if (ratingProperties.getStarRating() != null)
                    {
                        elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                           OpenMetadataProperty.STARS.name,
                                                                           StarRating.getOpenTypeName(),
                                                                           ratingProperties.getStarRating().name());
                    }
                }
                else if (properties instanceof SearchKeywordProperties searchKeywordProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DISPLAY_NAME.name,
                                                                         searchKeywordProperties.getDisplayName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESCRIPTION.name,
                                                                         searchKeywordProperties.getDescription());
                }
                else if (properties instanceof ReferenceableProperties referenceableProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                         referenceableProperties.getQualifiedName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.IDENTIFIER.name,
                                                                         referenceableProperties.getIdentifier());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DISPLAY_NAME.name,
                                                                         referenceableProperties.getDisplayName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESCRIPTION.name,
                                                                         referenceableProperties.getDescription());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.VERSION_IDENTIFIER.name,
                                                                         referenceableProperties.getVersionIdentifier());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.URL.name,
                                                                         referenceableProperties.getURL());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.CATEGORY.name,
                                                                         referenceableProperties.getCategory());

                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                            OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                            referenceableProperties.getAdditionalProperties());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.FINGERPRINT.name,
                                                                         referenceableProperties.getFingerprint());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.FINGERPRINT_ALGORITHM.name,
                                                                         referenceableProperties.getFingerprintAlgorithm());

                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                       OpenMetadataProperty.HASH.name,
                                                                       referenceableProperties.getHash());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.HASH_ALGORITHM.name,
                                                                         referenceableProperties.getHashAlgorithm());

                    if (properties instanceof ImplementationSnippetProperties implementationSnippetProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.SNIPPET.name,
                                                                             implementationSnippetProperties.getSnippet());
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.IMPLEMENTATION_LANGUAGE.name,
                                                                             implementationSnippetProperties.getImplementationLanguage());
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.USAGE.name,
                                                                             implementationSnippetProperties.getUsage());
                    }

                    if (properties instanceof StorageVolumeProperties storageVolumeProperties)
                    {
                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.STORAGE_CAPACITY.name,
                                                                           storageVolumeProperties.getStorageCapacity());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.UNITS.name,
                                                                             storageVolumeProperties.getUnits());

                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.RELATIVE_UNCERTAINTY.name,
                                                                           storageVolumeProperties.getRelativeUncertainty());

                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.ABSOLUTE_UNCERTAINTY.name,
                                                                           storageVolumeProperties.getAbsoluteUncertainty());
                    }

                    if (properties instanceof ActorProperties)
                    {
                        if (properties instanceof ActorProfileProperties)
                        {
                            if (properties instanceof PersonProperties personProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.COURTESY_TITLE.name,
                                                                                     personProperties.getCourtesyTitle());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.INITIALS.name,
                                                                                     personProperties.getInitials());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.GIVEN_NAMES.name,
                                                                                     personProperties.getGivenNames());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SURNAME.name,
                                                                                     personProperties.getSurname());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FULL_NAME.name,
                                                                                     personProperties.getFullName());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PRONOUNS.name,
                                                                                     personProperties.getPronouns());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.JOB_TITLE.name,
                                                                                     personProperties.getJobTitle());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.EMPLOYEE_NUMBER.name,
                                                                                     personProperties.getEmployeeNumber());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.EMPLOYEE_TYPE.name,
                                                                                     personProperties.getEmployeeType());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PREFERRED_LANGUAGE.name,
                                                                                     personProperties.getPreferredLanguage());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.RESIDENT_COUNTRY.name,
                                                                                     personProperties.getResidentCountry());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.TIME_ZONE.name,
                                                                                     personProperties.getTimeZone());
                            }
                            else if (properties instanceof TeamProperties teamProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.TEAM_TYPE.name,
                                                                                     teamProperties.getTeamType());
                            }
                        }
                        else if (properties instanceof ActorRoleProperties actorRoleProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SCOPE.name,
                                                                                 actorRoleProperties.getScope());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.ACTOR_ROLE_GROUPS.name,
                                                                                      actorRoleProperties.getActorRoleGroups());


                            if (properties instanceof PersonRoleProperties personRoleProperties)
                            {
                                if (properties instanceof GovernanceRoleProperties governanceRoleProperties)
                                {
                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                                                      governanceRoleProperties.getDomainIdentifier());
                                }

                                if ((Boolean.TRUE.equals(personRoleProperties.getHeadCountLimitSet())) || (personRoleProperties.getHeadCount() != null))
                                {
                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.HEAD_COUNT.name,
                                                                                      OpenMetadataProperty.HEAD_COUNT.intValueOrDefault(personRoleProperties.getHeadCount()));
                                }
                            }
                            else if (properties instanceof TeamRoleProperties teamRoleProperties)
                            {
                                if ((Boolean.TRUE.equals(teamRoleProperties.getHeadCountLimitSet())) || (teamRoleProperties.getHeadCount() != null))
                                {
                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.HEAD_COUNT.name,
                                                                                      OpenMetadataProperty.HEAD_COUNT.intValueOrDefault(teamRoleProperties.getHeadCount()));
                                }
                            }
                        }
                        else if (properties instanceof UserIdentityProperties userIdentityProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USER_ID.name,
                                                                                 userIdentityProperties.getUserId());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DISTINGUISHED_NAME.name,
                                                                                 userIdentityProperties.getDistinguishedName());
                        }
                    }
                    else if (properties instanceof AssetProperties assetProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.RESOURCE_NAME.name,
                                                                             assetProperties.getResourceName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name,
                                                                             assetProperties.getDeployedImplementationType());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                             assetProperties.getNamespacePath());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.SOURCE.name,
                                                                             assetProperties.getSource());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.ARTIFACT_ROLE.name,
                                                                             assetProperties.getArtifactRole());

                        if (properties instanceof RunnableSoftwareComponentProperties runnableSoftwareComponentProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.RUNTIME_ENVIRONMENT_TYPE.name,
                                                                                 runnableSoftwareComponentProperties.getRuntimeEnvironmentType());
                        }
                        else if (properties instanceof ProcessProperties processProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.EXPECTED_BEHAVIOUR.name,
                                                                                 processProperties.getExpectedBehaviour());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.FORMULA.name,
                                                                                 processProperties.getFormula());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.FORMULA_TYPE.name,
                                                                                 processProperties.getFormulaType());
                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.PRIORITY.name,
                                                                              processProperties.getPriority());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.REQUESTED_TIME.name,
                                                                               processProperties.getRequestedTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.REQUESTED_START_TIME.name,
                                                                               processProperties.getRequestedStartTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.START_TIME.name,
                                                                               processProperties.getStartTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.DUE_TIME.name,
                                                                               processProperties.getDueTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.LAST_REVIEW_TIME.name,
                                                                               processProperties.getLastReviewTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.LAST_PAUSE_TIME.name,
                                                                               processProperties.getLastPauseTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.LAST_RESUME_TIME.name,
                                                                               processProperties.getLastResumeTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.COMPLETION_TIME.name,
                                                                               processProperties.getCompletionTime());
                            if (processProperties.getActivityStatus() != null)
                            {
                                elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                   OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                   ActivityStatus.getOpenTypeName(),
                                                                                   processProperties.getActivityStatus().name());
                            }

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                               OpenMetadataProperty.USER_DEFINED_ACTIVITY_STATUS.name,
                                                                               processProperties.getUserDefinedActivityStatus());

                            if (properties instanceof DeployedSoftwareComponentProperties deployedSoftwareComponentProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.IMPLEMENTATION_LANGUAGE.name,
                                                                                     deployedSoftwareComponentProperties.getImplementationLanguage());

                                if (deployedSoftwareComponentProperties instanceof IntegrationConnectorProperties integrationConnectorProperties)
                                {
                                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                          OpenMetadataProperty.USES_BLOCKING_CALLS.name,
                                                                                          integrationConnectorProperties.getUsesBlockingCalls());
                                }
                            }
                            else if (properties instanceof ActionProperties actionProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SITUATION.name,
                                                                                     actionProperties.getSituation());

                                if (properties instanceof MeetingProperties meetingProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.OBJECTIVE.name,
                                                                                         meetingProperties.getObjective());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.MINUTES.name,
                                                                                              meetingProperties.getMinutes());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.DECISIONS.name,
                                                                                              meetingProperties.getDecisions());
                                }
                                else if (properties instanceof EngineActionProperties engineActionProperties)
                                {
                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                                                      engineActionProperties.getDomainIdentifier());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.REQUEST_TYPE.name,
                                                                                         engineActionProperties.getRequestType());
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                                            engineActionProperties.getRequestParameters());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.REQUESTER_USER_ID.name,
                                                                                         engineActionProperties.getRequesterUserId());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.EXECUTOR_ENGINE_GUID.name,
                                                                                         engineActionProperties.getExecutorEngineGUID());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.EXECUTOR_ENGINE_NAME.name,
                                                                                         engineActionProperties.getExecutorEngineName());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.GOVERNANCE_ACTION_TYPE_GUID.name,
                                                                                         engineActionProperties.getGovernanceActionTypeGUID());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.GOVERNANCE_ACTION_TYPE_NAME.name,
                                                                                         engineActionProperties.getGovernanceActionTypeName());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PROCESS_NAME.name,
                                                                                         engineActionProperties.getProcessName());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                         engineActionProperties.getISCQualifiedName());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PROCESS_STEP_GUID.name,
                                                                                         engineActionProperties.getProcessStepGUID());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PROCESS_STEP_NAME.name,
                                                                                         engineActionProperties.getProcessStepName());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.RECEIVED_GUARDS.name,
                                                                                              engineActionProperties.getReceivedGuards());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.MANDATORY_GUARDS.name,
                                                                                              engineActionProperties.getMandatoryGuards());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PROCESSING_ENGINE_USER_ID.name,
                                                                                         engineActionProperties.getProcessingEngineUserId());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.COMPLETION_GUARDS.name,
                                                                                              engineActionProperties.getCompletionGuards());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.COMPLETION_MESSAGE.name,
                                                                                         engineActionProperties.getCompletionMessage());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name,
                                                                                              engineActionProperties.getDefaultZoneMembership());
                                }
                                else if (properties instanceof ReviewProperties reviewProperties)
                                {
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                         OpenMetadataProperty.REVIEW_DATE.name,
                                                                                         reviewProperties.getReviewDate());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.COMMENT.name,
                                                                                         reviewProperties.getComment());

                                    if (properties instanceof AnnotationReviewProperties annotationReviewProperties)
                                    {
                                        if (annotationReviewProperties.getAnnotationStatus() != null)
                                        {
                                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                               OpenMetadataProperty.ANNOTATION_STATUS.name,
                                                                                               AnnotationStatus.getOpenTypeName(),
                                                                                               annotationReviewProperties.getAnnotationStatus().name());
                                        }
                                    }
                                }
                            }
                        }
                        else if (properties instanceof DataAssetProperties dataAssetProperties)
                        {
                            if (dataAssetProperties.getContentStatus() != null)
                            {
                                elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                   OpenMetadataProperty.CONTENT_STATUS.name,
                                                                                   ContentStatus.getOpenTypeName(),
                                                                                   dataAssetProperties.getContentStatus().name());
                            }

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USER_DEFINED_CONTENT_STATUS.name,
                                                                                 dataAssetProperties.getUserDefinedContentStatus());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.AUTHORS.name,
                                                                                      dataAssetProperties.getAuthors());

                            if (properties instanceof DataFeedProperties)
                            {
                                if (properties instanceof TopicProperties topicProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.TOPIC_TYPE.name,
                                                                                         topicProperties.getTopicType());
                                }
                            }
                            else if (properties instanceof DataSetProperties dataSetProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMULA.name,
                                                                                     dataSetProperties.getFormula());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMULA_TYPE.name,
                                                                                     dataSetProperties.getFormulaType());

                                if (properties instanceof MediaCollectionProperties mediaCollectionProperties)
                                {
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.EMBEDDED_METADATA.name,
                                                                                            mediaCollectionProperties.getEmbeddedMetadata());
                                }
                                else if (properties instanceof SavedQueryProperties savedQueryProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.QUERY_URL.name,
                                                                                         savedQueryProperties.getQueryURL());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.QUERY_REQUEST_BODY.name,
                                                                                         savedQueryProperties.getQueryRequestBody());
                                }
                                else if (properties instanceof MetadataCollectionProperties metadataCollectionProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.MANAGED_METADATA_COLLECTION_ID.name,
                                                                                         metadataCollectionProperties.getManagedMetadataCollectionId());
                                }
                                else if (properties instanceof DashboardProperties dashboardProperties)
                                {
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.ALIASES.name,
                                                                                              dashboardProperties.getAliases());
                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.REFRESH_TIME_INTERVAL.name,
                                                                                       dashboardProperties.getRefreshTimeInterval());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.LAYOUT_STYLE.name,
                                                                                         dashboardProperties.getLayoutStyle());
                                }
                                else if (properties instanceof ReportProperties reportProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PURPOSE.name,
                                                                                         reportProperties.getPurpose());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.START_TIME.name,
                                                                                       reportProperties.getStartTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.COMPLETION_TIME.name,
                                                                                       reportProperties.getCompletionTime());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.COMPLETION_MESSAGE.name,
                                                                                         reportProperties.getCompletionMessage());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.CREATED_TIME.name,
                                                                                       reportProperties.getCreatedTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.LAST_MODIFIED_TIME.name,
                                                                                       reportProperties.getLastModifiedTime());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.LAST_MODIFIER.name,
                                                                                         reportProperties.getLastModifier());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.OUTPUT_FORMAT.name,
                                                                                         reportProperties.getOutputFormat());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.REPORT_PARAMETERS.name,
                                                                                         reportProperties.getReportParameters());

                                    if (properties instanceof ConnectorActivityReportProperties connectorActivityReportProperties)
                                    {
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.SERVER_NAME.name,
                                                                                             connectorActivityReportProperties.getServerName());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.CONNECTOR_ID.name,
                                                                                             connectorActivityReportProperties.getConnectorId());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.CONNECTOR_NAME.name,
                                                                                             connectorActivityReportProperties.getConnectorName());
                                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                           OpenMetadataProperty.CONNECTOR_START_DATE.name,
                                                                                           connectorActivityReportProperties.getConnectorStartDate());
                                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                           OpenMetadataProperty.REFRESH_START_DATE.name,
                                                                                           connectorActivityReportProperties.getRefreshStartDate());
                                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                           OpenMetadataProperty.REFRESH_COMPLETION_DATE.name,
                                                                                           connectorActivityReportProperties.getRefreshCompletionDate());
                                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                           OpenMetadataProperty.CONNECTOR_DISCONNECT_DATE.name,
                                                                                           connectorActivityReportProperties.getConnectorDisconnectDate());
                                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                                  OpenMetadataProperty.CREATED_ELEMENTS.name,
                                                                                                  connectorActivityReportProperties.getCreatedElements());
                                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                                  OpenMetadataProperty.UPDATED_ELEMENTS.name,
                                                                                                  connectorActivityReportProperties.getUpdatedElements());
                                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                                  OpenMetadataProperty.DELETED_ELEMENTS.name,
                                                                                                  connectorActivityReportProperties.getDeletedElements());

                                    }
                                    else if (properties instanceof IncidentReportProperties incidentReportProperties)
                                    {
                                        elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                          OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                                                          incidentReportProperties.getDomainIdentifier());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.BACKGROUND.name,
                                                                                             incidentReportProperties.getBackground());
                                        if (incidentReportProperties.getIncidentStatus() != null)
                                        {
                                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                               OpenMetadataProperty.INCIDENT_STATUS.name,
                                                                                               IncidentReportStatus.getOpenTypeName(),
                                                                                               incidentReportProperties.getIncidentStatus().name());
                                        }

                                        elementProperties = propertyHelper.addIntMapProperty(elementProperties,
                                                                                             OpenMetadataProperty.INCIDENT_CLASSIFIERS.name,
                                                                                             incidentReportProperties.getIncidentClassifiers());
                                    }
                                    else if (properties instanceof SurveyReportProperties surveyReportProperties)
                                    {
                                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                                OpenMetadataProperty.ANALYSIS_PARAMETERS.name,
                                                                                                surveyReportProperties.getAnalysisParameters());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.ANALYSIS_STEP.name,
                                                                                             surveyReportProperties.getAnalysisStep());
                                    }
                                }
                                else if (properties instanceof SecretsCollectionProperties secretsCollectionProperties)
                                {
                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                         OpenMetadataProperty.REFRESH_TIME_INTERVAL.name,
                                                                                         secretsCollectionProperties.getRefreshTimeInterval());
                                }
                            }
                            else if (properties instanceof DataStoreProperties dataStoreProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PATH_NAME.name,
                                                                                     dataStoreProperties.getPathName());

                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.STORE_CREATE_TIME.name,
                                                                                   dataStoreProperties.getStoreCreateTime());

                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.STORE_UPDATE_TIME.name,
                                                                                   dataStoreProperties.getStoreUpdateTime());
                                if (properties instanceof DatabaseProperties databaseProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.DATABASE_INSTANCE.name,
                                                                                         databaseProperties.getDatabaseInstance());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.IMPORTED_FROM.name,
                                                                                         databaseProperties.getImportedFrom());
                                }
                                else if (properties instanceof DataFileProperties dataFileProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.FILE_NAME.name,
                                                                                         dataFileProperties.getFileName());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.FILE_TYPE.name,
                                                                                         dataFileProperties.getFileType());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.FILE_EXTENSION.name,
                                                                                         dataFileProperties.getFileExtension());

                                    if (properties instanceof CSVFileProperties csvFileProperties)
                                    {
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.DELIMITER_CHARACTER.name,
                                                                                             String.valueOf(csvFileProperties.getDelimiterCharacter()));
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.QUOTE_CHARACTER.name,
                                                                                             String.valueOf(csvFileProperties.getQuoteCharacter()));
                                    }
                                    else if (properties instanceof MediaFileProperties mediaFileProperties)
                                    {
                                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                                OpenMetadataProperty.EMBEDDED_METADATA.name,
                                                                                                mediaFileProperties.getEmbeddedMetadata());
                                    }
                                }
                                else if (properties instanceof DocumentStoreProperties documentStoreProperties)
                                {
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.EMBEDDED_METADATA.name,
                                                                                            documentStoreProperties.getEmbeddedMetadata());
                                }
                            }
                            else if (properties instanceof DataValueProperties dataValueProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DATA_FORMAT.name,
                                                                                     dataValueProperties.getDataFormat());
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.LENGTH.name,
                                                                                  dataValueProperties.getLength());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DATA_TYPE.name,
                                                                                     dataValueProperties.getDataType());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.USAGE.name,
                                                                                     dataValueProperties.getUsage());

                                if (properties instanceof LiteralDataValueProperties literalDataValueProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.DATA_VALUE.name,
                                                                                         literalDataValueProperties.getDataValue());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.DATA_VALUE_LIST.name,
                                                                                              literalDataValueProperties.getDataValueList());
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.DATA_VALUE_MAP.name,
                                                                                            literalDataValueProperties.getDataValueMap());
                                }
                            }
                        }
                        else if (properties instanceof InfrastructureProperties infrastructureProperties)
                        {
                            if (infrastructureProperties.getDeploymentStatus() != null)
                            {
                                elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                   OpenMetadataProperty.DEPLOYMENT_STATUS.name,
                                                                                   DeploymentStatus.getOpenTypeName(),
                                                                                   infrastructureProperties.getDeploymentStatus().name());
                            }

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USER_DEFINED_DEPLOYMENT_STATUS.name,
                                                                                 infrastructureProperties.getUserDefinedDeploymentStatus());

                            if (properties instanceof ITInfrastructureProperties itInfrastructureProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                   OpenMetadataProperty.USER_ID.name,
                                                                                   itInfrastructureProperties.getUserId());
                            }
                        }
                    }
                    else if (properties instanceof AuthoredReferenceableProperties authoredReferenceableProperties)
                    {
                        if (authoredReferenceableProperties.getContentStatus() != null)
                        {
                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                               OpenMetadataProperty.CONTENT_STATUS.name,
                                                                               ContentStatus.getOpenTypeName(),
                                                                               authoredReferenceableProperties.getContentStatus().name());
                        }

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.USER_DEFINED_CONTENT_STATUS.name,
                                                                             authoredReferenceableProperties.getUserDefinedContentStatus());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.AUTHORS.name,
                                                                                  authoredReferenceableProperties.getAuthors());

                        if (properties instanceof OperatingPlatformProperties operatingPlatformProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.OPERATING_SYSTEM.name,
                                                                                 operatingPlatformProperties.getOperatingSystem());

                            if (operatingPlatformProperties.getByteOrdering() != null)
                            {
                                elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                   OpenMetadataProperty.BYTE_ORDERING.name,
                                                                                   ByteOrdering.getOpenTypeName(),
                                                                                   operatingPlatformProperties.getByteOrdering().name());
                            }

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.OPERATING_SYSTEM_PATCH_LEVEL.name,
                                                                                 operatingPlatformProperties.getOperatingSystemPatchLevel());
                        }

                        if (properties instanceof StatementOfApplicabilityProperties statementOfApplicabilityProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SCOPE.name,
                                                                                 statementOfApplicabilityProperties.getScope());

                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.REVIEW_DATE.name,
                                                                               statementOfApplicabilityProperties.getReviewDate());
                        }

                        if (properties instanceof AnnotationProperties annotationProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ANNOTATION_TYPE.name,
                                                                                 annotationProperties.getAnnotationType());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ANNOTATION_SUBJECT.name,
                                                                                 annotationProperties.getAnnotationSubject());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.MEASUREMENT_SCOPE.name,
                                                                                 annotationProperties.getMeasurementScope());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.MEASUREMENT_STATE.name,
                                                                                 annotationProperties.getMeasurementState());

                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.MEASUREMENT_TIME.name,
                                                                               annotationProperties.getMeasurementTime());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SUMMARY.name,
                                                                                 annotationProperties.getSummary());

                            elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                 OpenMetadataProperty.SAMPLE_SIZE.name,
                                                                                 annotationProperties.getSampleSize());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                             OpenMetadataProperty.SAMPLE_PERCENT.name,
                                                                             annotationProperties.getSamplePercent());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SAMPLING_METHOD.name,
                                                                                 annotationProperties.getSamplingMethod());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.CONFIDENCE.name,
                                                                              annotationProperties.getConfidence());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.UNITS.name,
                                                                                 annotationProperties.getUnits());
                            elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                               OpenMetadataProperty.ABSOLUTE_UNCERTAINTY.name,
                                                                               annotationProperties.getAbsoluteUncertainty());
                            elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                               OpenMetadataProperty.RELATIVE_UNCERTAINTY.name,
                                                                               annotationProperties.getRelativeUncertainty());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.EXPRESSION.name,
                                                                                 annotationProperties.getExpression());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.EXPLANATION.name,
                                                                                 annotationProperties.getExplanation());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ANALYSIS_STEP.name,
                                                                                 annotationProperties.getAnalysisStep());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.JSON_PROPERTIES.name,
                                                                                 annotationProperties.getJsonProperties());

                            if (properties instanceof DataFieldAnnotationProperties dataFieldAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DATA_TYPE.name,
                                                                                     dataFieldAnnotationProperties.getDataType());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.MATCHING_VALUES.name,
                                                                                   dataFieldAnnotationProperties.getMatchingValues());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.NON_MATCHING_VALUES.name,
                                                                                   dataFieldAnnotationProperties.getNonMatchingValues());

                                if (properties instanceof ClassificationAnnotationProperties classificationAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.CLASSIFICATION_NAME.name,
                                                                                         classificationAnnotationProperties.getClassificationName());

                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.PROPERTIES.name,
                                                                                            classificationAnnotationProperties.getProperties());
                                }
                                else if (properties instanceof DataClassAnnotationProperties dataClassAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.SPECIFICATION.name,
                                                                                         dataClassAnnotationProperties.getSpecification());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.CANDIDATE_DATA_CLASS_GUIDS.name,
                                                                                              dataClassAnnotationProperties.getCandidateDataClassGUIDs());


                                }
                                else if (properties instanceof DataGrainAnnotationProperties dataGrainAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.GRANULARITY_BASIS.name,
                                                                                         dataGrainAnnotationProperties.getGranularityBasis());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.GRAIN_STATEMENT.name,
                                                                                         dataGrainAnnotationProperties.getGrainStatement());

                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.INTERVAL.name,
                                                                                       dataGrainAnnotationProperties.getInterval());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.CANDIDATE_DATA_GRAIN_GUIDS.name,
                                                                                              dataGrainAnnotationProperties.getCandidateDataGrainGUIDs());


                                }
                                else if (properties instanceof QualityAnnotationProperties qualityAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.QUALITY_DIMENSION.name,
                                                                                         qualityAnnotationProperties.getQualityDimension());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.QUALITY_DESCRIPTION.name,
                                                                                         qualityAnnotationProperties.getQualityDescription());

                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.QUALITY_SCORE.name,
                                                                                      qualityAnnotationProperties.getQualityScore());
                                }
                                else if (properties instanceof RelationshipAdviceAnnotationProperties relationshipAdviceAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.RELATED_ENTITY_GUID.name,
                                                                                         relationshipAdviceAnnotationProperties.getRelatedEntityGUID());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.RELATIONSHIP_TYPE_NAME.name,
                                                                                         relationshipAdviceAnnotationProperties.getRelationshipTypeName());

                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.RELATIONSHIP_PROPERTIES.name,
                                                                                            relationshipAdviceAnnotationProperties.getRelationshipProperties());
                                }
                                else if (properties instanceof RequestForActionProperties requestForActionProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.ACTION_SOURCE_NAME.name,
                                                                                         requestForActionProperties.getActionSourceName());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.ACTION_REQUESTED.name,
                                                                                         requestForActionProperties.getActionRequested());

                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.ACTION_PROPERTIES.name,
                                                                                            requestForActionProperties.getActionProperties());

                                    if (properties instanceof PathViolationAnnotationProperties pathViolationAnnotationProperties)
                                    {
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.RULE_VIOLATED.name,
                                                                                             pathViolationAnnotationProperties.getRuleViolated());

                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.OFFENDING_PATH.name,
                                                                                             pathViolationAnnotationProperties.getOffendingPath());

                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.EXPECTED_PATTERN.name,
                                                                                             pathViolationAnnotationProperties.getExpectedPattern());
                                    }
                                }
                                else if (properties instanceof FingerprintAnnotationProperties fingerprintAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.CHANGE_FINGERPRINT.name,
                                                                                         fingerprintAnnotationProperties.getChangeFingerprint());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.CHANGE_FINGERPRINT_ALGORITHM.name,
                                                                                         fingerprintAnnotationProperties.getChangeFingerprintAlgorithm());
                                }
                                else if (properties instanceof ResourceProfileAnnotationProperties resourceProfileAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.PROFILE_PROPERTY_NAMES.name,
                                                                                              resourceProfileAnnotationProperties.getProfilePropertyNames());

                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.LENGTH.name,
                                                                                      resourceProfileAnnotationProperties.getLength());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.INFERRED_DATA_TYPE.name,
                                                                                         resourceProfileAnnotationProperties.getInferredDataType());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.INFERRED_FORMAT.name,
                                                                                         resourceProfileAnnotationProperties.getInferredFormat());

                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.INFERRED_LENGTH.name,
                                                                                      resourceProfileAnnotationProperties.getInferredLength());

                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.INFERRED_PRECISION.name,
                                                                                      resourceProfileAnnotationProperties.getInferredPrecision());

                                    elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                      OpenMetadataProperty.INFERRED_SCALE.name,
                                                                                      resourceProfileAnnotationProperties.getInferredScale());

                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.PROFILE_START_DATE.name,
                                                                                       resourceProfileAnnotationProperties.getProfileStartDate());

                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.PROFILE_END_DATE.name,
                                                                                       resourceProfileAnnotationProperties.getProfileEndDate());

                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.PROFILE_PROPERTIES.name,
                                                                                            resourceProfileAnnotationProperties.getProfileProperties());

                                    elementProperties = propertyHelper.addBooleanMapProperty(elementProperties,
                                                                                             OpenMetadataProperty.PROFILE_FLAGS.name,
                                                                                             resourceProfileAnnotationProperties.getProfileFlags());

                                    elementProperties = propertyHelper.addDateMapProperty(elementProperties,
                                                                                          OpenMetadataProperty.PROFILE_DATES.name,
                                                                                          resourceProfileAnnotationProperties.getProfileDates());

                                    elementProperties = propertyHelper.addLongMapProperty(elementProperties,
                                                                                          OpenMetadataProperty.PROFILE_COUNTS.name,
                                                                                          resourceProfileAnnotationProperties.getProfileCounts());

                                    elementProperties = propertyHelper.addDoubleMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.PROFILE_DOUBLES.name,
                                                                                            resourceProfileAnnotationProperties.getProfileDoubles());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.VALUE_LIST.name,
                                                                                              resourceProfileAnnotationProperties.getValueList());

                                    elementProperties = propertyHelper.addIntMapProperty(elementProperties,
                                                                                         OpenMetadataProperty.VALUE_COUNT.name,
                                                                                         resourceProfileAnnotationProperties.getValueCount());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.VALUE_RANGE_FROM.name,
                                                                                         resourceProfileAnnotationProperties.getValueRangeFrom());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.VALUE_RANGE_TO.name,
                                                                                         resourceProfileAnnotationProperties.getValueRangeTo());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.AVERAGE_VALUE.name,
                                                                                         resourceProfileAnnotationProperties.getAverageValue());

                                }
                                else if (properties instanceof SemanticAnnotationProperties semanticAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.INFORMAL_TERM.name,
                                                                                         semanticAnnotationProperties.getInformalTerm());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.SUBJECT_AREA_NAME.name,
                                                                                         semanticAnnotationProperties.getSubjectAreaName());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.CANDIDATE_GLOSSARY_TERM_GUIDS.name,
                                                                                              semanticAnnotationProperties.getCandidateGlossaryTermGUIDs());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.CANDIDATE_SUBJECT_AREA_GUIDS.name,
                                                                                              semanticAnnotationProperties.getCandidateSubjectAreaGUIDs());
                                }
                            }
                            else if (properties instanceof ResourceMeasureAnnotationProperties resourceMeasureAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                        OpenMetadataProperty.RESOURCE_PROPERTIES.name,
                                                                                        resourceMeasureAnnotationProperties.getResourceProperties());

                                if (properties instanceof ResourcePhysicalStatusAnnotationProperties resourcePhysicalStatusAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.RESOURCE_CREATE_TIME.name,
                                                                                       resourcePhysicalStatusAnnotationProperties.getResourceCreateTime());

                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.RESOURCE_UPDATE_TIME.name,
                                                                                       resourcePhysicalStatusAnnotationProperties.getResourceUpdateTime());

                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.RESOURCE_LAST_ACCESSED_TIME.name,
                                                                                       resourcePhysicalStatusAnnotationProperties.getResourceLastAccessedTime());

                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.SIZE.name,
                                                                                       resourcePhysicalStatusAnnotationProperties.getSize());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.ENCODING_TYPE.name,
                                                                                         resourcePhysicalStatusAnnotationProperties.getEncodingType());
                                }
                                else if (properties instanceof SecurityPostureAnnotationProperties securityPostureAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addLongMapProperty(elementProperties,
                                                                                          OpenMetadataProperty.FINDING_COUNTS_BY_SEVERITY.name,
                                                                                          securityPostureAnnotationProperties.getFindingCountsBySeverity());

                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.RESOURCES_IN_SCOPE_COUNT.name,
                                                                                       securityPostureAnnotationProperties.getResourcesInScopeCount());

                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.RESOURCES_TESTED_COUNT.name,
                                                                                       securityPostureAnnotationProperties.getResourcesTestedCount());

                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.NEW_FINDING_COUNT.name,
                                                                                       securityPostureAnnotationProperties.getNewFindingCount());

                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.RESOLVED_FINDING_COUNT.name,
                                                                                       securityPostureAnnotationProperties.getResolvedFindingCount());
                                }
                            }
                            else if (properties instanceof DirectoryStructureAnnotationProperties directoryStructureAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PROPOSED_TEMPLATE.name,
                                                                                     directoryStructureAnnotationProperties.getProposedTemplate());

                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.HOMOGENEITY.name,
                                                                                  directoryStructureAnnotationProperties.getHomogeneity());

                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.CONFORMANCE_SCORE.name,
                                                                                  directoryStructureAnnotationProperties.getConformanceScore());
                            }
                            else if (properties instanceof SchemaAnalysisAnnotationProperties schemaAnalysisAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SCHEMA_NAME.name,
                                                                                     schemaAnalysisAnnotationProperties.getSchemaName());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SCHEMA_TYPE.name,
                                                                                     schemaAnalysisAnnotationProperties.getSchemaType());
                            }
                            else if (properties instanceof ContributorAnalysisAnnotationProperties contributorAnalysisAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.BUS_FACTOR.name,
                                                                                  contributorAnalysisAnnotationProperties.getBusFactor());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.TOTAL_CONTRIBUTOR_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getTotalContributorCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.ACTIVE_CONTRIBUTOR_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getActiveContributorCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.COMMIT_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getCommitCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.ACTIVE_COMMIT_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getActiveCommitCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.ISSUE_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getIssueCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.ACTIVE_ISSUE_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getActiveIssueCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.CONTRIBUTION_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getContributionCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.ACTIVE_CONTRIBUTION_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getActiveContributionCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.COPY_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getCopyCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.ACTIVE_COPY_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getActiveCopyCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.STARGAZER_COUNT.name,
                                                                                   contributorAnalysisAnnotationProperties.getStargazerCount());
                            }
                            else if (properties instanceof SecurityFindingAnnotationProperties securityFindingAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SEVERITY.name,
                                                                                     securityFindingAnnotationProperties.getSeverity());

                                elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                    OpenMetadataProperty.CVSS_SCORE.name,
                                                                                    securityFindingAnnotationProperties.getCvssScore());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.CVSS_VECTOR.name,
                                                                                     securityFindingAnnotationProperties.getCvssVector());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.VULNERABILITY_IDENTIFIERS.name,
                                                                                          securityFindingAnnotationProperties.getVulnerabilityIdentifiers());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.WEAKNESS_IDENTIFIERS.name,
                                                                                          securityFindingAnnotationProperties.getWeaknessIdentifiers());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.AFFECTED_LOCATION.name,
                                                                                     securityFindingAnnotationProperties.getAffectedLocation());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.EVIDENCE.name,
                                                                                     securityFindingAnnotationProperties.getEvidence());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.REMEDIATION.name,
                                                                                     securityFindingAnnotationProperties.getRemediation());

                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.EXPLOIT_AVAILABLE.name,
                                                                                      securityFindingAnnotationProperties.getExploitAvailable());
                                if (properties instanceof VulnerabilityAnnotationProperties vulnerabilityAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PACKAGE_URL.name,
                                                                                         vulnerabilityAnnotationProperties.getPackageURL());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.INSTALLED_VERSION.name,
                                                                                         vulnerabilityAnnotationProperties.getInstalledVersion());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.FIXED_VERSION.name,
                                                                                         vulnerabilityAnnotationProperties.getFixedVersion());

                                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                          OpenMetadataProperty.PATCH_AVAILABLE.name,
                                                                                          vulnerabilityAnnotationProperties.getPatchAvailable());
                                }
                                else if (properties instanceof PenetrationTestFindingAnnotationProperties penetrationTestFindingAnnotationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.ATTACK_VECTOR.name,
                                                                                         penetrationTestFindingAnnotationProperties.getAttackVector());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.ATTACK_TECHNIQUES.name,
                                                                                              penetrationTestFindingAnnotationProperties.getAttackTechniques());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PRIVILEGES_GAINED.name,
                                                                                         penetrationTestFindingAnnotationProperties.getPrivilegesGained());

                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.COMPROMISED_RESOURCES.name,
                                                                                              penetrationTestFindingAnnotationProperties.getCompromisedResources());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.REPRODUCTION_STEPS.name,
                                                                                         penetrationTestFindingAnnotationProperties.getReproductionSteps());
                                }
                            }
                            else if (properties instanceof CodeAnalysisAnnotationProperties codeAnalysisAnnotationProperties)
                            {
                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                  OpenMetadataProperty.FILE_COUNT.name,
                                                                                  codeAnalysisAnnotationProperties.getFileCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.LINE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getLineCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.CODE_LINE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getCodeLineCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.COMMENT_LINE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getCommentLineCount());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PRIMARY_LANGUAGE.name,
                                                                                     codeAnalysisAnnotationProperties.getPrimaryLanguage());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                  OpenMetadataProperty.LANGUAGE_COUNT.name,
                                                                                  codeAnalysisAnnotationProperties.getLanguageCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.PUBLIC_SYMBOL_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getPublicSymbolCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                  OpenMetadataProperty.ENTRY_POINT_COUNT.name,
                                                                                  codeAnalysisAnnotationProperties.getEntryPointCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DATA_READ_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDataReadCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DATA_CREATE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDataCreateCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DATA_UPDATE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDataUpdateCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DATA_DELETE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDataDeleteCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DATA_CHECKS_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDataChecksCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DATA_STORE_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDataStoreCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.EXTERNAL_CALL_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getExternalCallCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.FUNCTION_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getFunctionCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.CYCLOMATIC_COMPLEXITY_TOTAL.name,
                                                                                   codeAnalysisAnnotationProperties.getCyclomaticComplexityTotal());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                  OpenMetadataProperty.CYCLOMATIC_COMPLEXITY_MAX.name,
                                                                                  codeAnalysisAnnotationProperties.getCyclomaticComplexityMax());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                  OpenMetadataProperty.MAX_NESTING_DEPTH.name,
                                                                                  codeAnalysisAnnotationProperties.getMaxNestingDepth());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                  OpenMetadataProperty.TEST_FILE_COUNT.name,
                                                                                  codeAnalysisAnnotationProperties.getTestFileCount());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.DOCUMENTED_SYMBOL_COUNT.name,
                                                                                   codeAnalysisAnnotationProperties.getDocumentedSymbolCount());
                            }
                        }
                        else if (properties instanceof CollectionProperties collectionProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PURPOSE.name,
                                                                                 collectionProperties.getPurpose());

                            if (collectionProperties instanceof ResultsSetProperties resultsSetProperties)
                            {
                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.CREATED_TIME.name,
                                                                                   resultsSetProperties.getCreatedTime());
                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.START_TIME.name,
                                                                                   resultsSetProperties.getStartTime());
                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.COMPLETION_TIME.name,
                                                                                   resultsSetProperties.getCompletionTime());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.COMPLETION_MESSAGE.name,
                                                                                     resultsSetProperties.getCompletionMessage());
                            }

                            if (collectionProperties instanceof AgreementProperties)
                            {
                                if (collectionProperties instanceof DigitalSubscriptionProperties digitalSubscriptionProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.SUPPORT_LEVEL.name,
                                                                                         digitalSubscriptionProperties.getSupportLevel());
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.SERVICE_LEVELS.name,
                                                                                            digitalSubscriptionProperties.getServiceLevels());
                                }
                            }
                            else if (collectionProperties instanceof BusinessCapabilityProperties businessCapabilityProperties)
                            {
                                if (businessCapabilityProperties.getBusinessCapabilityType() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.BUSINESS_CAPABILITY_TYPE.name,
                                                                                       BusinessCapabilityType.getOpenTypeName(),
                                                                                       businessCapabilityProperties.getBusinessCapabilityType().name());
                                }

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.BUSINESS_IMPLEMENTATION_TYPE.name,
                                                                                     businessCapabilityProperties.getBusinessImplementationType());
                            }
                            else if (collectionProperties instanceof DigitalProductProperties digitalProductProperties)
                            {
                                if (digitalProductProperties.getDeploymentStatus() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.DEPLOYMENT_STATUS.name,
                                                                                       DeploymentStatus.getOpenTypeName(),
                                                                                       digitalProductProperties.getDeploymentStatus().name());
                                }

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.USER_DEFINED_DEPLOYMENT_STATUS.name,
                                                                                     digitalProductProperties.getUserDefinedDeploymentStatus());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PRODUCT_NAME.name,
                                                                                     digitalProductProperties.getProductName());

                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.INTRODUCTION_DATE.name,
                                                                                   digitalProductProperties.getIntroductionDate());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.MATURITY.name,
                                                                                     digitalProductProperties.getMaturity());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SERVICE_LIFE.name,
                                                                                     digitalProductProperties.getServiceLife());

                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.NEXT_VERSION_DATE.name,
                                                                                   digitalProductProperties.getNextVersionDate());

                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.WITHDRAW_DATE.name,
                                                                                   digitalProductProperties.getWithdrawDate());
                            }
                            else if (collectionProperties instanceof GlossaryProperties glossaryProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LANGUAGE.name,
                                                                                     glossaryProperties.getLanguage());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.USAGE.name,
                                                                                     glossaryProperties.getUsage());
                            }
                            else if (collectionProperties instanceof InformationSupplyChainProperties informationSupplyChainProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SCOPE.name,
                                                                                     informationSupplyChainProperties.getScope());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.DATA_PROCESSING_PURPOSES.name,
                                                                                          informationSupplyChainProperties.getDataProcessingPurposes());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.INTEGRATION_STYLE.name,
                                                                                     informationSupplyChainProperties.getIntegrationStyle());
                                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                        OpenMetadataProperty.ESTIMATED_VOLUMETRICS.name,
                                                                                        informationSupplyChainProperties.getEstimatedVolumetrics());
                            }
                            else if (collectionProperties instanceof ReportTypeProperties reportTypeProperties)
                            {
                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.CREATED_TIME.name,
                                                                                   reportTypeProperties.getCreatedTime());
                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.LAST_MODIFIED_TIME.name,
                                                                                   reportTypeProperties.getLastModifiedTime());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LAST_MODIFIER.name,
                                                                                     reportTypeProperties.getLastModifier());

                                if (properties instanceof ReportSpecProperties reportSpecProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.MICROFLOW.name,
                                                                                         reportSpecProperties.getMicroflow());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.TARGET_TYPE_NAME.name,
                                                                                         reportSpecProperties.getTargetTypeName());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.ALIASES.name,
                                                                                              reportSpecProperties.getAliases());
                                    elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                              OpenMetadataProperty.OUTPUT_TYPES.name,
                                                                                              reportSpecProperties.getOutputTypes());
                                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                          OpenMetadataProperty.INCLUDE_PREAMBLE.name,
                                                                                          reportSpecProperties.getIncludePreamble());
                                }
                            }
                            else if (collectionProperties instanceof SecurityListProperties securityListProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DISTINGUISHED_NAME.name,
                                                                                     securityListProperties.getDistinguishedName());
                            }
                            else if (properties instanceof SubjectAreaProperties subjectAreaProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SCOPE.name,
                                                                                     subjectAreaProperties.getScope());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.USAGE.name,
                                                                                     subjectAreaProperties.getUsage());
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                                                  subjectAreaProperties.getDomainIdentifier());
                            }
                            else if (collectionProperties instanceof WorkingSetProperties workingSetProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DISPOSITION.name,
                                                                                     workingSetProperties.getDisposition());
                            }
                        }
                        else if (properties instanceof DataValueSpecificationProperties dataValueSpecificationProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                                 dataValueSpecificationProperties.getNamespacePath());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.MATCH_PROPERTY_NAMES.name,
                                                                                      dataValueSpecificationProperties.getMatchPropertyNames());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.MATCH_THRESHOLD.name,
                                                                              dataValueSpecificationProperties.getMatchThreshold());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SPECIFICATION.name,
                                                                                 dataValueSpecificationProperties.getSpecification());

                            elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                    OpenMetadataProperty.SPECIFICATION_DETAILS.name,
                                                                                    dataValueSpecificationProperties.getSpecificationDetails());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DATA_TYPE.name,
                                                                                 dataValueSpecificationProperties.getDataType());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.UNITS.name,
                                                                                 dataValueSpecificationProperties.getUnits());

                            elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                              OpenMetadataProperty.ABSOLUTE_UNCERTAINTY.name,
                                                                              dataValueSpecificationProperties.getAbsoluteUncertainty());

                            elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                               OpenMetadataProperty.RELATIVE_UNCERTAINTY.name,
                                                                               dataValueSpecificationProperties.getRelativeUncertainty());

                            if (properties instanceof DataClassProperties dataClassProperties)
                            {
                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.ALLOWS_DUPLICATE_VALUES.name,
                                                                                      dataClassProperties.getAllowsDuplicateValues());

                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.IS_CASE_SENSITIVE.name,
                                                                                      dataClassProperties.getIsCaseSensitive());

                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.IS_NULLABLE.name,
                                                                                      dataClassProperties.getIsNullable());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DEFAULT_VALUE.name,
                                                                                     dataClassProperties.getDefaultValue());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.AVERAGE_VALUE.name,
                                                                                     dataClassProperties.getAverageValue());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.VALUE_LIST.name,
                                                                                          dataClassProperties.getValueList());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.VALUE_RANGE_FROM.name,
                                                                                     dataClassProperties.getValueRangeFrom());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.VALUE_RANGE_TO.name,
                                                                                     dataClassProperties.getValueRangeTo());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.SAMPLE_VALUES.name,
                                                                                          dataClassProperties.getSampleValues());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.DATA_PATTERNS.name,
                                                                                          dataClassProperties.getDataPatterns());
                            }
                            else if (properties instanceof DataGrainProperties dataGrainProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.GRANULARITY_BASIS.name,
                                                                                     dataGrainProperties.getGranularityBasis());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.GRAIN_STATEMENT.name,
                                                                                     dataGrainProperties.getGrainStatement());

                                elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                   OpenMetadataProperty.INTERVAL.name,
                                                                                   dataGrainProperties.getInterval());
                            }
                            else if (properties instanceof MeasurementSpecificationProperties measurementSpecificationProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.COMPLETENESS_DECLARED.name,
                                                                                     measurementSpecificationProperties.getCompletenessDeclared());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.CONFIDENCE_FORM.name,
                                                                                     measurementSpecificationProperties.getConfidenceForm());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.UNCERTAINTY_FORM.name,
                                                                                     measurementSpecificationProperties.getUncertaintyForm());
                                elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                        OpenMetadataProperty.ABSENCE_SENTENCES.name,
                                                                                        measurementSpecificationProperties.getAbsenceSentences());
                            }
                        }
                        else if (properties instanceof DataFolderLayoutSpecificationProperties dataFolderLayoutSpecificationProperties)
                        {
                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.APPLIES_TO.name,
                                                                                      dataFolderLayoutSpecificationProperties.getAppliesTo());
                        }
                        else if (properties instanceof PathSegmentSpecificationProperties pathSegmentSpecificationProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SEGMENT_TYPE.name,
                                                                                 pathSegmentSpecificationProperties.getSegmentType());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.NAME_PATTERN.name,
                                                                                 pathSegmentSpecificationProperties.getNamePattern());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.TOKEN_SEPARATOR.name,
                                                                                 pathSegmentSpecificationProperties.getTokenSeparator());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.KEY_SEPARATOR.name,
                                                                                 pathSegmentSpecificationProperties.getKeySeparator());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ARTIFACT_ROLE.name,
                                                                                 pathSegmentSpecificationProperties.getArtifactRole());
                        }
                        else if (properties instanceof DataFieldProperties dataFieldProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                                 dataFieldProperties.getNamespacePath());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.ALIASES.name,
                                                                                      dataFieldProperties.getAliases());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.NAME_PATTERNS.name,
                                                                                      dataFieldProperties.getNamePatterns());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DEFAULT_VALUE.name,
                                                                                 dataFieldProperties.getDefaultValue());

                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.IS_NULLABLE.name,
                                                                                  dataFieldProperties.getIsNullable());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DATA_TYPE.name,
                                                                                 dataFieldProperties.getDataType());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.UNITS.name,
                                                                                 dataFieldProperties.getUnits());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.MINIMUM_LENGTH.name,
                                                                              dataFieldProperties.getMinimumLength());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.LENGTH.name,
                                                                              dataFieldProperties.getLength());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.PRECISION.name,
                                                                              dataFieldProperties.getPrecision());

                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.IS_PARTITION_KEY.name,
                                                                                  dataFieldProperties.getIsPartitionKey());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.PARTITION_KEY_POSITION.name,
                                                                              dataFieldProperties.getPartitionKeyPosition());

                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.ALLOWS_DUPLICATE_VALUES.name,
                                                                                  dataFieldProperties.getAllowsDuplicateValues());

                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.ORDERED_VALUES.name,
                                                                                  dataFieldProperties.getOrderedValues());

                            if (dataFieldProperties.getSortOrder() != null)
                            {
                                elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                   OpenMetadataProperty.SORT_ORDER.name,
                                                                                   DataItemSortOrder.getOpenTypeName(),
                                                                                   dataFieldProperties.getSortOrder().name());
                            }
                        }
                        else if (properties instanceof DataStructureProperties dataStructureProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                                 dataStructureProperties.getNamespacePath());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.NAME_PATTERNS.name,
                                                                                      dataStructureProperties.getNamePatterns());
                        }
                        else if (properties instanceof DesignModelElementProperties designModelElementProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.CANONICAL_NAME.name,
                                                                                 designModelElementProperties.getCanonicalName());

                            if (properties instanceof SolutionComponentProperties solutionComponentProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.SOLUTION_COMPONENT_TYPE.name,
                                                                                     solutionComponentProperties.getSolutionComponentType());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PLANNED_DEPLOYED_IMPLEMENTATION_TYPE.name,
                                                                                     solutionComponentProperties.getPlannedDeployedImplementationType());

                                if (solutionComponentProperties.getDeploymentStatus() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.DEPLOYMENT_STATUS.name,
                                                                                       DeploymentStatus.getOpenTypeName(),
                                                                                       solutionComponentProperties.getDeploymentStatus().name());
                                }

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.USER_DEFINED_DEPLOYMENT_STATUS.name,
                                                                                     solutionComponentProperties.getUserDefinedDeploymentStatus());
                            }
                            else if (properties instanceof SolutionPortProperties solutionPortProperties)
                            {
                                if (solutionPortProperties.getDirection() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.DIRECTION.name,
                                                                                       SolutionPortDirection.getOpenTypeName(),
                                                                                       solutionPortProperties.getDirection().name());
                                }
                            }
                        }
                        else if (properties instanceof DecisionProperties decisionProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SUMMARY.name,
                                                                                 decisionProperties.getSummary());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SCOPE.name,
                                                                                 decisionProperties.getScope());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USAGE.name,
                                                                                 decisionProperties.getUsage());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.IMPORTANCE.name,
                                                                                 decisionProperties.getImportance());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DISPOSITION.name,
                                                                                 decisionProperties.getDisposition());
                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.IMPLICATIONS.name,
                                                                                      decisionProperties.getImplications());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.NOTES.name,
                                                                                 decisionProperties.getNotes());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.START_TIME.name,
                                                                               decisionProperties.getStartTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.LAST_REVIEW_TIME.name,
                                                                               decisionProperties.getLastReviewTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.NEXT_REVIEW_TIME.name,
                                                                               decisionProperties.getNextReviewTime());
                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.EXPIRY_TIME.name,
                                                                               decisionProperties.getExpiryTime());
                        }
                        else if (properties instanceof DesignPatternProperties designPatternProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.CONTEXT.name,
                                                                                 designPatternProperties.getContext());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PROBLEM_STATEMENT.name,
                                                                                 designPatternProperties.getProblemStatement());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PROBLEM_EXAMPLE.name,
                                                                                 designPatternProperties.getProblemExample());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SOLUTION_DESCRIPTION.name,
                                                                                 designPatternProperties.getSolutionDescription());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SOLUTION_EXAMPLE.name,
                                                                                 designPatternProperties.getSolutionExample());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USAGE.name,
                                                                                 designPatternProperties.getUsage());
                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.FORCES.name,
                                                                                      designPatternProperties.getForces());
                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.BENEFITS.name,
                                                                                      designPatternProperties.getBenefits());
                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.LIABILITIES.name,
                                                                                      designPatternProperties.getLiabilities());

                        }
                        else if (properties instanceof ExternalReferenceProperties externalReferenceProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.REFERENCE_TITLE.name,
                                                                                 externalReferenceProperties.getReferenceTitle());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.REFERENCE_ABSTRACT.name,
                                                                                 externalReferenceProperties.getReferenceAbstract());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.AUTHORS.name,
                                                                                      externalReferenceProperties.getAuthors());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ORGANIZATION.name,
                                                                                 externalReferenceProperties.getOrganization());

                            elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                    OpenMetadataProperty.SOURCES.name,
                                                                                    externalReferenceProperties.getSources());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.LICENSE.name,
                                                                                 externalReferenceProperties.getLicense());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.COPYRIGHT.name,
                                                                                 externalReferenceProperties.getCopyright());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ATTRIBUTION.name,
                                                                                 externalReferenceProperties.getAttribution());

                            if (properties instanceof RelatedMediaProperties relatedMediaProperties)
                            {
                                if (relatedMediaProperties.getMediaType() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.MEDIA_TYPE.name,
                                                                                       MediaType.getOpenTypeName(),
                                                                                       relatedMediaProperties.getMediaType().name());
                                }

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.MEDIA_TYPE_OTHER_ID.name,
                                                                                     relatedMediaProperties.getMediaTypeOtherId());

                                if (relatedMediaProperties.getDefaultMediaUsage() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.DEFAULT_MEDIA_USAGE.name,
                                                                                       MediaUsage.getOpenTypeName(),
                                                                                       relatedMediaProperties.getDefaultMediaUsage().name());
                                }

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DEFAULT_MEDIA_USAGE_OTHER_ID.name,
                                                                                     relatedMediaProperties.getDefaultMediaUsageOtherId());
                            }
                            else if (properties instanceof CitedDocumentProperties citedDocumentProperties)
                            {
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.NUMBER_OF_PAGES.name,
                                                                                  citedDocumentProperties.getNumberOfPages());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PAGE_RANGE.name,
                                                                                     citedDocumentProperties.getPageRange());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PUBLICATION_SERIES.name,
                                                                                     citedDocumentProperties.getPublicationSeries());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PUBLICATION_SERIES_VOLUME.name,
                                                                                     citedDocumentProperties.getPublicationSeriesVolume());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PUBLISHER.name,
                                                                                     citedDocumentProperties.getPublisher());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.EDITION.name,
                                                                                     citedDocumentProperties.getEdition());

                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.FIRST_PUB_DATE.name,
                                                                                   citedDocumentProperties.getFirstPublicationDate());
                                elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                   OpenMetadataProperty.PUBLICATION_DATE.name,
                                                                                   citedDocumentProperties.getPublicationDate());

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PUBLICATION_CITY.name,
                                                                                     citedDocumentProperties.getPublicationCity());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.PUBLICATION_YEAR.name,
                                                                                     citedDocumentProperties.getPublicationYear());

                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.PUBLICATION_NUMBERS.name,
                                                                                          citedDocumentProperties.getPublicationNumbers());
                            }
                        }
                        else if (properties instanceof GlossaryTermProperties glossaryTermProperties)
                        {
                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.ALIASES.name,
                                                                                      glossaryTermProperties.getAliases());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SUMMARY.name,
                                                                                 glossaryTermProperties.getSummary());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.EXAMPLES.name,
                                                                                 glossaryTermProperties.getExamples());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.ABBREVIATION.name,
                                                                                 glossaryTermProperties.getAbbreviation());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USAGE.name,
                                                                                 glossaryTermProperties.getUsage());
                        }
                        else if (properties instanceof GovernanceDefinitionProperties governanceDefinitionProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SUMMARY.name,
                                                                                 governanceDefinitionProperties.getSummary());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SCOPE.name,
                                                                                 governanceDefinitionProperties.getScope());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USAGE.name,
                                                                                 governanceDefinitionProperties.getUsage());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.IMPORTANCE.name,
                                                                                 governanceDefinitionProperties.getImportance());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                                              governanceDefinitionProperties.getDomainIdentifier());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.IMPLICATIONS.name,
                                                                                      governanceDefinitionProperties.getImplications());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.OUTCOMES.name,
                                                                                      governanceDefinitionProperties.getOutcomes());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.RESULTS.name,
                                                                                      governanceDefinitionProperties.getResults());

                            if (governanceDefinitionProperties instanceof GovernanceStrategyProperties governanceStrategyProperties)
                            {
                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.BUSINESS_IMPERATIVES.name,
                                                                                          governanceStrategyProperties.getBusinessImperatives());
                            }
                            else if (governanceDefinitionProperties instanceof GovernanceControlProperties governanceControlProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.IMPLEMENTATION_DESCRIPTION.name,
                                                                                     governanceControlProperties.getImplementationDescription());

                                if (properties instanceof DataLensProperties dataLensProperties)
                                {
                                    elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                        OpenMetadataProperty.MAX_LONGITUDE.name,
                                                                                        dataLensProperties.getMaxLongitude());
                                    elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                        OpenMetadataProperty.MIN_LONGITUDE.name,
                                                                                        dataLensProperties.getMinLongitude());
                                    elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                        OpenMetadataProperty.MAX_LATITUDE.name,
                                                                                        dataLensProperties.getMaxLatitude());
                                    elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                        OpenMetadataProperty.MIN_LATITUDE.name,
                                                                                        dataLensProperties.getMinLatitude());
                                    elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                        OpenMetadataProperty.MAX_HEIGHT.name,
                                                                                        dataLensProperties.getMaxHeight());
                                    elementProperties = propertyHelper.addFloatProperty(elementProperties,
                                                                                        OpenMetadataProperty.MIN_HEIGHT.name,
                                                                                        dataLensProperties.getMinHeight());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.DATA_COLLECTION_START_TIME.name,
                                                                                       dataLensProperties.getDataCollectionStartTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.DATA_COLLECTION_END_TIME.name,
                                                                                       dataLensProperties.getDataCollectionEndTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.DATA_VALIDITY_START_TIME.name,
                                                                                       dataLensProperties.getDataValidityStartTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.DATA_VALIDITY_END_TIME.name,
                                                                                       dataLensProperties.getDataValidityEndTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.DATA_COVERAGE_START_TIME.name,
                                                                                       dataLensProperties.getDataCoverageStartTime());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.DATA_COVERAGE_END_TIME.name,
                                                                                       dataLensProperties.getDataCoverageEndTime());
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.SCOPE_ELEMENTS.name,
                                                                                            dataLensProperties.getScopeElements());
                                }
                                else if (governanceControlProperties instanceof GovernanceActionProperties governanceActionProperties)
                                {
                                    if (governanceActionProperties instanceof GovernanceActionTypeProperties governanceActionTypeProperties)
                                    {
                                        elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                          OpenMetadataProperty.WAIT_TIME.name,
                                                                                          governanceActionTypeProperties.getWaitTime());

                                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                                  OpenMetadataProperty.PRODUCED_GUARDS.name,
                                                                                                  governanceActionTypeProperties.getProducedGuards());

                                        if (governanceActionProperties instanceof GovernanceActionProcessStepProperties governanceActionProcessStepProperties)
                                        {
                                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                                 OpenMetadataProperty.IGNORE_MULTIPLE_TRIGGERS.name,
                                                                                                 governanceActionProcessStepProperties.getIgnoreMultipleTriggers());
                                        }
                                    }
                                }
                                else if (governanceControlProperties instanceof GovernanceMetricProperties governanceMetricProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.MEASUREMENT.name,
                                                                                         governanceMetricProperties.getMeasurement());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.TARGET.name,
                                                                                         governanceMetricProperties.getTarget());
                                }
                                else if (governanceControlProperties instanceof NotificationTypeProperties notificationTypeProperties)
                                {
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.PLANNED_START_DATE.name,
                                                                                       notificationTypeProperties.getPlannedStartDate());
                                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                          OpenMetadataProperty.MULTIPLE_NOTIFICATIONS_PERMITTED.name,
                                                                                          notificationTypeProperties.getMultipleNotificationsPermitted());
                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.MINIMUM_NOTIFICATION_INTERVAL.name,
                                                                                       notificationTypeProperties.getMinimumNotificationInterval());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.LAST_NOTIFICATION.name,
                                                                                       notificationTypeProperties.getLastNotification());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.NEXT_SCHEDULED_NOTIFICATION.name,
                                                                                       notificationTypeProperties.getNextScheduledNotification());
                                    elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                                       OpenMetadataProperty.NOTIFICATION_COUNT.name,
                                                                                       notificationTypeProperties.getNotificationCount());
                                    elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                                       OpenMetadataProperty.PLANNED_COMPLETION_DATE.name,
                                                                                       notificationTypeProperties.getPlannedCompletionDate());
                                }
                                else if (governanceControlProperties instanceof GovernanceRuleProperties governanceRuleProperties)
                                {
                                    if (governanceRuleProperties instanceof NamingStandardRuleProperties namingStandardRuleProperties)
                                    {
                                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                                  OpenMetadataProperty.NAME_PATTERNS.name,
                                                                                                  namingStandardRuleProperties.getNamePatterns());
                                    }
                                    else if (governanceRuleProperties instanceof LayoutStandardRuleProperties layoutStandardRuleProperties)
                                    {
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.ENFORCEMENT_MODE.name,
                                                                                             layoutStandardRuleProperties.getEnforcementMode());
                                    }
                                    else if (governanceRuleProperties instanceof DataQualityRuleProperties dataQualityRuleProperties)
                                    {
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.QUALITY_DIMENSION.name,
                                                                                             dataQualityRuleProperties.getQualityDimension());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.CHECK_TYPE.name,
                                                                                             dataQualityRuleProperties.getCheckType());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.METRIC.name,
                                                                                             dataQualityRuleProperties.getMetric());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.SEVERITY.name,
                                                                                             dataQualityRuleProperties.getSeverity());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.BUSINESS_IMPACT.name,
                                                                                             dataQualityRuleProperties.getBusinessImpact());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.METHOD.name,
                                                                                             dataQualityRuleProperties.getMethod());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.UNITS.name,
                                                                                             dataQualityRuleProperties.getUnits());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.SCHEDULE.name,
                                                                                             dataQualityRuleProperties.getSchedule());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.SCHEDULER.name,
                                                                                             dataQualityRuleProperties.getScheduler());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.EXPRESSION.name,
                                                                                             dataQualityRuleProperties.getExpression());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.QUALITY_ENGINE.name,
                                                                                             dataQualityRuleProperties.getQualityEngine());
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.COMPARISON_OPERATOR.name,
                                                                                             dataQualityRuleProperties.getComparisonOperator());
                                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                                  OpenMetadataProperty.THRESHOLD_VALUES.name,
                                                                                                  dataQualityRuleProperties.getThresholdValues());
                                    }
                                }
                                else if (governanceControlProperties instanceof SecurityAccessControlProperties)
                                {
                                    if (properties instanceof GovernanceZoneProperties governanceZoneProperties)
                                    {
                                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                             OpenMetadataProperty.CRITERIA.name,
                                                                                             governanceZoneProperties.getCriteria());
                                    }
                                    else if (properties instanceof ServiceAccessControlProperties serviceAccessControlProperties)
                                    {
                                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                                OpenMetadataProperty.MAPPING_PROPERTIES.name,
                                                                                                serviceAccessControlProperties.getMappingProperties());
                                    }
                                }
                                else if (governanceControlProperties instanceof TermsAndConditionsProperties termsAndConditionsProperties)
                                {
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.ENTITLEMENTS.name,
                                                                                            termsAndConditionsProperties.getEntitlements());
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.RESTRICTIONS.name,
                                                                                            termsAndConditionsProperties.getRestrictions());
                                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                            OpenMetadataProperty.OBLIGATIONS.name,
                                                                                            termsAndConditionsProperties.getObligations());
                                }

                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.IMPLEMENTATION_DESCRIPTION.name,
                                                                                     governanceControlProperties.getImplementationDescription());
                            }
                            else if (governanceDefinitionProperties instanceof RegulationProperties regulationProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.REGULATION_SOURCE.name,
                                                                                     regulationProperties.getRegulationSource());
                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.REGULATORS.name,
                                                                                          regulationProperties.getRegulators());
                            }
                        }
                        else if (properties instanceof ProjectProperties projectProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.MISSION.name,
                                                                                 projectProperties.getMission());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SCOPE.name,
                                                                                 projectProperties.getScope());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.SUCCESS_CRITERIA.name,
                                                                                      projectProperties.getSuccessCriteria());

                            elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                      OpenMetadataProperty.DATA_PROCESSING_PURPOSES.name,
                                                                                      projectProperties.getDataProcessingPurposes());

                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.PRIORITY.name,
                                                                              projectProperties.getPriority());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PROJECT_PHASE.name,
                                                                                 projectProperties.getProjectPhase());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PROJECT_HEALTH.name,
                                                                                 projectProperties.getProjectHealth());

                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PROJECT_STATUS.name,
                                                                                 projectProperties.getProjectStatus());

                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.PLANNED_START_DATE.name,
                                                                               projectProperties.getPlannedStartDate());

                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.ACTUAL_START_DATE.name,
                                                                               projectProperties.getActualStartDate());

                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.PLANNED_COMPLETION_DATE.name,
                                                                               projectProperties.getPlannedCompletionDate());

                            elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                               OpenMetadataProperty.ACTUAL_COMPLETION_DATE.name,
                                                                               projectProperties.getActualCompletionDate());
                        }
                        else if (properties instanceof SchemaElementProperties)
                        {
                            if (properties instanceof SchemaTypeProperties schemaTypeProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.USAGE.name,
                                                                                     schemaTypeProperties.getUsage());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.ENCODING_STANDARD.name,
                                                                                     schemaTypeProperties.getEncodingStandard());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                                     schemaTypeProperties.getNamespacePath());

                                if (properties instanceof APIOperationProperties apiOperationProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PATH.name,
                                                                                         apiOperationProperties.getPath());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.COMMAND.name,
                                                                                         apiOperationProperties.getCommand());
                                }
                                else if (properties instanceof ComplexSchemaTypeProperties)
                                {
                                    if (properties instanceof APIParameterListProperties apiParameterListProperties)
                                    {
                                        elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                             OpenMetadataProperty.REQUIRED.name,
                                                                                             apiParameterListProperties.getRequired());
                                    }
                                }
                                else if (properties instanceof SimpleSchemaTypeProperties simpleSchemaTypeProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.DATA_TYPE.name,
                                                                                         simpleSchemaTypeProperties.getDataType());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.DEFAULT_VALUE.name,
                                                                                         simpleSchemaTypeProperties.getDefaultValue());
                                }
                                else if (properties instanceof LiteralSchemaTypeProperties literalSchemaTypeProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.DATA_TYPE.name,
                                                                                         literalSchemaTypeProperties.getDataType());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.FIXED_VALUE.name,
                                                                                         literalSchemaTypeProperties.getFixedValue());
                                }
                            }
                            else if (properties instanceof SchemaAttributeProperties schemaAttributeProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                                     schemaAttributeProperties.getNamespacePath());
                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.ALLOWS_DUPLICATE_VALUES.name,
                                                                                      schemaAttributeProperties.getAllowsDuplicateValues());
                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.ORDERED_VALUES.name,
                                                                                      schemaAttributeProperties.getOrderedValues());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.DEFAULT_VALUE_OVERRIDE.name,
                                                                                     schemaAttributeProperties.getDefaultValueOverride());
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.MINIMUM_LENGTH.name,
                                                                                  schemaAttributeProperties.getMinimumLength());
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.LENGTH.name,
                                                                                  schemaAttributeProperties.getLength());
                                elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                                  OpenMetadataProperty.PRECISION.name,
                                                                                  schemaAttributeProperties.getPrecision());
                                elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                      OpenMetadataProperty.IS_NULLABLE.name,
                                                                                      schemaAttributeProperties.getIsNullable());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.NATIVE_CLASS.name,
                                                                                     schemaAttributeProperties.getNativeClass());
                                elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                          OpenMetadataProperty.ALIASES.name,
                                                                                          schemaAttributeProperties.getAliases());
                                if (schemaAttributeProperties.getSortOrder() != null)
                                {
                                    elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                                       OpenMetadataProperty.SORT_ORDER.name,
                                                                                       DataItemSortOrder.getOpenTypeName(),
                                                                                       schemaAttributeProperties.getSortOrder().name());
                                }

                                if (properties instanceof PathSegmentAttributeProperties pathSegmentAttributeProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.SEGMENT_TYPE.name,
                                                                                         pathSegmentAttributeProperties.getSegmentType());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.NAME_PATTERN.name,
                                                                                         pathSegmentAttributeProperties.getNamePattern());

                                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                          OpenMetadataProperty.MULTIPLE.name,
                                                                                          pathSegmentAttributeProperties.getMultiple());

                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.ARTIFACT_ROLE.name,
                                                                                         pathSegmentAttributeProperties.getArtifactRole());
                                }
                                else if (properties instanceof APIParameterProperties apiParameterProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PARAMETER_TYPE.name,
                                                                                         apiParameterProperties.getParameterType());
                                }

                                if (properties instanceof DisplayDataFieldProperties displayDataFieldProperties)
                                {
                                    elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                          OpenMetadataProperty.INPUT_FIELD.name,
                                                                                          displayDataFieldProperties.getInputField());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PLACEMENT_KIND.name,
                                                                                         displayDataFieldProperties.getPlacementKind());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.SPAN.name,
                                                                                         displayDataFieldProperties.getSpan());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PRESENTATION_STYLE.name,
                                                                                         displayDataFieldProperties.getPresentationStyle());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.MARKDOWN_CONTENT.name,
                                                                                         displayDataFieldProperties.getMarkdownContent());
                                }
                                else if (properties instanceof DisplayDataContainerProperties displayDataContainerProperties)
                                {
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.RENDERER.name,
                                                                                         displayDataContainerProperties.getRenderer());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PLACEMENT_KIND.name,
                                                                                         displayDataContainerProperties.getPlacementKind());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.SPAN.name,
                                                                                         displayDataContainerProperties.getSpan());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.PRESENTATION_STYLE.name,
                                                                                         displayDataContainerProperties.getPresentationStyle());
                                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                         OpenMetadataProperty.MARKDOWN_CONTENT.name,
                                                                                         displayDataContainerProperties.getMarkdownContent());
                                }
                            }
                        }
                        else if (properties instanceof ValidValueDefinitionProperties validValueDefinitionProperties)
                        {
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                                 validValueDefinitionProperties.getNamespacePath());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.USAGE.name,
                                                                                 validValueDefinitionProperties.getUsage());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.DATA_TYPE.name,
                                                                                 validValueDefinitionProperties.getDataType());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.SCOPE.name,
                                                                                 validValueDefinitionProperties.getScope());
                            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                 OpenMetadataProperty.PREFERRED_VALUE.name,
                                                                                 validValueDefinitionProperties.getPreferredValue());
                            elementProperties = propertyHelper.addBooleanProperty(elementProperties,
                                                                                  OpenMetadataProperty.IS_CASE_SENSITIVE.name,
                                                                                  validValueDefinitionProperties.getIsCaseSensitive());
                            elementProperties = propertyHelper.addIntProperty(elementProperties,
                                                                              OpenMetadataProperty.ORDINAL.name,
                                                                              validValueDefinitionProperties.getOrdinal());
                        }
                    }
                    else if (properties instanceof CommentProperties commentProperties)
                    {
                        if (commentProperties.getCommentType() != null)
                        {
                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                               OpenMetadataProperty.COMMENT_TYPE.name,
                                                                               CommentType.getOpenTypeName(),
                                                                               commentProperties.getCommentType().name());
                        }
                    }
                    else if (properties instanceof CommunityProperties communityProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.MISSION.name,
                                                                             communityProperties.getMission());
                    }
                    else if (properties instanceof ConnectionProperties connectionProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.USER_ID.name,
                                                                             connectionProperties.getUserId());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.ENCRYPTED_PASSWORD.name,
                                                                             connectionProperties.getEncryptedPassword());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CLEAR_PASSWORD.name,
                                                                             connectionProperties.getClearPassword());

                        elementProperties = propertyHelper.addMapProperty(elementProperties,
                                                                          OpenMetadataProperty.CONFIGURATION_PROPERTIES.name,
                                                                          connectionProperties.getConfigurationProperties());

                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                                OpenMetadataProperty.SECURED_PROPERTIES.name,
                                                                                connectionProperties.getSecuredProperties());
                    }
                    else if (properties instanceof ConnectorTypeProperties connectorTypeProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.SUPPORTED_ASSET_TYPE_NAME.name,
                                                                             connectorTypeProperties.getSupportedAssetTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.SUPPORTED_DEPLOYED_IMPLEMENTATION_TYPE.name,
                                                                             connectorTypeProperties.getSupportedDeployedImplementationType());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.EXPECTED_DATA_FORMAT.name,
                                                                             connectorTypeProperties.getExpectedDataFormat());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONNECTOR_PROVIDER_CLASS_NAME.name,
                                                                             connectorTypeProperties.getConnectorProviderClassName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONNECTOR_FRAMEWORK_NAME.name,
                                                                             connectorTypeProperties.getConnectorFrameworkName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONNECTOR_INTERFACE_LANGUAGE.name,
                                                                             connectorTypeProperties.getConnectorInterfaceLanguage());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.CONNECTOR_INTERFACES.name,
                                                                                  connectorTypeProperties.getConnectorInterfaces());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.TARGET_TECHNOLOGY_SOURCE.name,
                                                                             connectorTypeProperties.getTargetTechnologySource());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.TARGET_TECHNOLOGY_NAME.name,
                                                                             connectorTypeProperties.getTargetTechnologyName());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.TARGET_TECHNOLOGY_INTERFACES.name,
                                                                                  connectorTypeProperties.getTargetTechnologyInterfaces());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.TARGET_TECHNOLOGY_VERSIONS.name,
                                                                                  connectorTypeProperties.getTargetTechnologyVersions());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.RECOGNIZED_ADDITIONAL_PROPERTIES.name,
                                                                                  connectorTypeProperties.getRecognizedAdditionalProperties());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.RECOGNIZED_SECURED_PROPERTIES.name,
                                                                                  connectorTypeProperties.getRecognizedSecuredProperties());

                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.RECOGNIZED_CONFIGURATION_PROPERTIES.name,
                                                                                  connectorTypeProperties.getRecognizedConfigurationProperties());
                    }
                    else if (properties instanceof ContactDetailsProperties contactDetailsProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONTACT_TYPE.name,
                                                                             contactDetailsProperties.getContactType());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONTACT_METHOD_SERVICE.name,
                                                                             contactDetailsProperties.getContactMethodService());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.CONTACT_METHOD_VALUE.name,
                                                                             contactDetailsProperties.getContactMethodValue());

                        if (contactDetailsProperties.getContactMethodType() != null)
                        {
                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                               OpenMetadataProperty.CONTACT_METHOD_TYPE.name,
                                                                               ContactMethodType.getOpenTypeName(),
                                                                               contactDetailsProperties.getContactMethodType().name());
                        }
                    }
                    else if (properties instanceof ContextEventProperties contextEventProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.EVENT_EFFECT.name,
                                                                             contextEventProperties.getEventEffect());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.PLANNED_START_DATE.name,
                                                                           contextEventProperties.getPlannedStartDate());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.ACTUAL_START_DATE.name,
                                                                           contextEventProperties.getActualStartDate());

                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.PLANNED_DURATION.name,
                                                                           contextEventProperties.getPlannedDuration());

                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.ACTUAL_DURATION.name,
                                                                           contextEventProperties.getActualDuration());

                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.REPEAT_INTERVAL.name,
                                                                           contextEventProperties.getRepeatInterval());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.PLANNED_COMPLETION_DATE.name,
                                                                           contextEventProperties.getPlannedCompletionDate());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.ACTUAL_COMPLETION_DATE.name,
                                                                           contextEventProperties.getActualCompletionDate());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.PLANNED_START_DATE.name,
                                                                           contextEventProperties.getPlannedStartDate());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.REFERENCE_EFFECTIVE_FROM.name,
                                                                           contextEventProperties.getReferenceEffectiveFrom());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.REFERENCE_EFFECTIVE_TO.name,
                                                                           contextEventProperties.getReferenceEffectiveTo());
                    }
                    else if (properties instanceof ContributionRecordProperties contributionRecordProperties)
                    {
                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.KARMA_POINTS.name,
                                                                           contributionRecordProperties.getKarmaPoints());
                    }
                    else if (properties instanceof EndpointProperties endpointProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.NETWORK_ADDRESS.name,
                                                                             endpointProperties.getNetworkAddress());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.PROTOCOL.name,
                                                                             endpointProperties.getProtocol());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.ENCRYPTION_METHOD.name,
                                                                             endpointProperties.getEncryptionMethod());
                    }
                    else if (properties instanceof ExternalIdProperties externalIdProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.KEY.name,
                                                                             externalIdProperties.getKey());
                        if (externalIdProperties.getKeyPattern() != null)
                        {
                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                               OpenMetadataProperty.KEY_PATTERN.name,
                                                                               KeyPattern.getOpenTypeName(),
                                                                               externalIdProperties.getKeyPattern().name());
                        }

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.EXT_INSTANCE_TYPE_NAME.name,
                                                                             externalIdProperties.getExternalInstanceTypeName());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.EXT_INSTANCE_CREATED_BY.name,
                                                                             externalIdProperties.getExternalInstanceCreatedBy());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.EXT_INSTANCE_CREATION_TIME.name,
                                                                           externalIdProperties.getExternalInstanceCreationTime());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.EXT_INSTANCE_LAST_UPDATED_BY.name,
                                                                             externalIdProperties.getExternalInstanceLastUpdatedBy());

                        elementProperties = propertyHelper.addDateProperty(elementProperties,
                                                                           OpenMetadataProperty.EXT_INSTANCE_LAST_UPDATE_TIME.name,
                                                                           externalIdProperties.getExternalInstanceLastUpdateTime());

                        elementProperties = propertyHelper.addLongProperty(elementProperties,
                                                                           OpenMetadataProperty.EXT_INSTANCE_VERSION.name,
                                                                           externalIdProperties.getExternalInstanceVersion());
                    }
                    else if (properties instanceof MetadataRepositoryCohortProperties metadataRepositoryCohortProperties)
                    {
                        elementProperties = propertyHelper.addStringArrayProperty(elementProperties,
                                                                                  OpenMetadataProperty.COHORT_TOPICS.name,
                                                                                  metadataRepositoryCohortProperties.getCohortTopics());
                    }
                    else if (properties instanceof PortProperties portProperties)
                    {
                        if (portProperties.getPortType() != null)
                        {
                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                               OpenMetadataProperty.PORT_TYPE.name,
                                                                               PortType.getOpenTypeName(),
                                                                               portProperties.getPortType().name());
                        }

                    }
                    else if (properties instanceof PropertyFacetProperties propertyFacetProperties)
                    {
                        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                             OpenMetadataProperty.PROPERTIES.name,
                                                                             propertyFacetProperties.getProperties());
                    }
                    else if (properties instanceof SoftwareCapabilityProperties softwareCapabilityProperties)
                    {
                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.RESOURCE_NAME.name,
                                                                             softwareCapabilityProperties.getResourceName());


                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.NAMESPACE_PATH.name,
                                                                             softwareCapabilityProperties.getNamespacePath());

                        if (softwareCapabilityProperties.getDeploymentStatus() != null)
                        {
                            elementProperties = propertyHelper.addEnumProperty(elementProperties,
                                                                               OpenMetadataProperty.DEPLOYMENT_STATUS.name,
                                                                               DeploymentStatus.getOpenTypeName(),
                                                                               softwareCapabilityProperties.getDeploymentStatus().name());
                        }

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.USER_DEFINED_DEPLOYMENT_STATUS.name,
                                                                             softwareCapabilityProperties.getUserDefinedDeploymentStatus());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.PATCH_LEVEL.name,
                                                                             softwareCapabilityProperties.getPatchLevel());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.SOURCE.name,
                                                                             softwareCapabilityProperties.getSource());

                        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                             OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name,
                                                                             softwareCapabilityProperties.getDeployedImplementationType());

                        if (properties instanceof ResourceManagerProperties resourceManagerProperties)
                        {
                            if (properties instanceof ChangeManagementLibraryProperties changeManagementLibraryProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LIBRARY_TYPE.name,
                                                                                     changeManagementLibraryProperties.getLibraryType());
                            }
                            else if (properties instanceof FileSystemProperties fileSystemProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.FORMAT.name,
                                                                                     fileSystemProperties.getFormat());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.ENCRYPTION.name,
                                                                                     fileSystemProperties.getEncryption());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.CANONICAL_MOUNT_POINT.name,
                                                                                     fileSystemProperties.getCanonicalMountPoint());
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LOCAL_MOUNT_POINT.name,
                                                                                     fileSystemProperties.getLocalMountPoint());
                            }
                            else if (properties instanceof SoftwareLibraryProperties softwareLibraryProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LIBRARY_TYPE.name,
                                                                                     softwareLibraryProperties.getLibraryType());
                            }
                            else if (properties instanceof SourceControlLibraryProperties sourceControlLibraryProperties)
                            {
                                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                                     OpenMetadataProperty.LIBRARY_TYPE.name,
                                                                                     sourceControlLibraryProperties.getLibraryType());
                            }
                        }
                    }
                }
                else if (properties instanceof TranslationDetailProperties translationDetailProperties)
                {
                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DISPLAY_NAME.name,
                                                                         translationDetailProperties.getDisplayName());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.DESCRIPTION.name,
                                                                         translationDetailProperties.getDescription());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LANGUAGE.name,
                                                                         translationDetailProperties.getLanguage());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LANGUAGE_CODE.name,
                                                                         translationDetailProperties.getLanguageCode());

                    elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                         OpenMetadataProperty.LOCALE.name,
                                                                         translationDetailProperties.getLocale());

                    elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                            OpenMetadataProperty.ADDITIONAL_TRANSLATIONS.name,
                                                                            translationDetailProperties.getAdditionalTranslations());
                }

                elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                     OpenMetadataProperty.LEGAL.name,
                                                                     openMetadataRootProperties.getLegal());

                elementProperties = propertyHelper.addPropertyMap(elementProperties,
                                                                  openMetadataRootProperties.getExtendedProperties());
            }

            return elementProperties;
        }

        return null;
    }

}
