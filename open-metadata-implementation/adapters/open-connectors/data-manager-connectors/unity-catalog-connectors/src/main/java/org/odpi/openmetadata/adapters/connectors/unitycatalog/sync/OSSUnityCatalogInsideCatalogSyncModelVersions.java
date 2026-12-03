/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.unitycatalog.sync;

import org.odpi.openmetadata.adapters.connectors.controls.UnityCatalogDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.ffdc.UCAuditCode;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.ModelVersionInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.ModelVersionProperties;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.resource.OSSUnityCatalogResourceConnector;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.integration.context.IntegrationContext;
import org.odpi.openmetadata.frameworks.integration.iterator.IntegrationIterator;
import org.odpi.openmetadata.frameworks.integration.iterator.MemberAction;
import org.odpi.openmetadata.frameworks.integration.iterator.MemberElement;
import org.odpi.openmetadata.frameworks.integration.iterator.RelatedElementsIterator;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.enums.PermittedSynchronization;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipBeanProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.analytics.DeployedAnalyticsModelProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides the specialist methods for working with the versions of a Unity Catalog (UC) Registered Model.
 * Each version is catalogued as a DeployedAnalyticsModel asset that is linked to the asset for its registered
 * model with a ProcessHierarchy relationship, and anchored to the schema.  A version has no name of its own in
 * Unity Catalog: it is identified by the full name of its registered model and its version number, which is
 * stored in the asset's resourceName and versionIdentifier respectively.
 */
public class OSSUnityCatalogInsideCatalogSyncModelVersions extends OSSUnityCatalogInsideCatalogSyncBase
{
    private static final String ucElementTypeName = "model_version";

    /*
     * The registered model whose versions are being synchronized.
     */
    private String schemaGUID    = null;
    private String modelFullName = null;


    /**
     * Set up the model version synchronizer.
     *
     * @param connectorName name of this connector
     * @param context context for the connector
     * @param catalogTargetName the catalog target name
     * @param serverGUID guid of the UC server asset
     * @param catalogGUID guid of the catalog
     * @param metadataCollectionGUID guid of the metadata collection for this server
     * @param metadataCollectionQualifiedName name of the metadata collection for this server
     * @param ucFullNameToEgeriaGUID map of full names from UC to the GUID of the entity in Egeria.
     * @param targetPermittedSynchronization the policy that controls the direction of metadata exchange
     * @param ucConnector connector for accessing UC
     * @param ucServerEndpoint the server endpoint used to constructing the qualified names
     * @param templates templates supplied through the catalog target
     * @param configurationProperties configuration properties supplied through the catalog target
     * @param auditLog logging destination
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     * @throws InvalidParameterException the template is missing
     */
    public OSSUnityCatalogInsideCatalogSyncModelVersions(String                           connectorName,
                                                         IntegrationContext               context,
                                                         String                           catalogTargetName,
                                                         String                           serverGUID,
                                                         String                           catalogGUID,
                                                         String                           metadataCollectionGUID,
                                                         String                           metadataCollectionQualifiedName,
                                                         Map<String, String>              ucFullNameToEgeriaGUID,
                                                         PermittedSynchronization         targetPermittedSynchronization,
                                                         OSSUnityCatalogResourceConnector ucConnector,
                                                         String                           ucServerEndpoint,
                                                         Map<String, String>              templates,
                                                         Map<String, Object>              configurationProperties,
                                                         AuditLog                         auditLog) throws UserNotAuthorizedException,
                                                                                                           InvalidParameterException
    {
        super(connectorName,
              context,
              catalogTargetName,
              serverGUID,
              catalogGUID,
              metadataCollectionGUID,
              metadataCollectionQualifiedName,
              ucFullNameToEgeriaGUID,
              targetPermittedSynchronization,
              ucConnector,
              ucServerEndpoint,
              OpenMetadataType.DEPLOYED_ANALYTICS_MODEL.typeName,
              UnityCatalogDeployedImplementationType.OSS_UC_REGISTERED_MODEL_VERSION,
              templates,
              configurationProperties,
              null,
              null,
              auditLog);
    }


    /**
     * Synchronize the versions of a registered model.
     *
     * @param schemaGUID unique identifier of the schema that the registered model belongs to
     * @param modelGUID unique identifier of the registered model in Egeria
     * @param modelFullName full name of the registered model in Unity Catalog
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException security error
     * @throws ConnectorCheckedException logic error in properties
     */
    void refreshModel(String schemaGUID,
                      String modelGUID,
                      String modelFullName) throws InvalidParameterException,
                                                   PropertyServerException,
                                                   UserNotAuthorizedException,
                                                   ConnectorCheckedException
    {
        this.schemaGUID    = schemaGUID;
        this.modelFullName = modelFullName;

        super.refresh(modelGUID, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName, null);
    }


    /**
     * Review all the versions of the registered model that are stored in Egeria.
     *
     * @param parentGUID unique identifier of the registered model
     * @param parentRelationshipTypeName relationship type between the registered model and its versions
     * @param relationshipProperties optional properties for the relationship
     * @return iterator
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException security error
     * @throws ConnectorCheckedException problem extracting properties
     */
    @Override
    protected IntegrationIterator refreshEgeria(String                     parentGUID,
                                                String                     parentRelationshipTypeName,
                                                RelationshipBeanProperties relationshipProperties) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          ConnectorCheckedException
    {
        RelatedElementsIterator versionIterator = new RelatedElementsIterator(metadataCollectionGUID,
                                                                              catalogTargetName,
                                                                              connectorName,
                                                                              parentGUID,
                                                                              parentRelationshipTypeName,
                                                                              1,
                                                                              entityTypeName,
                                                                              context,
                                                                              targetPermittedSynchronization,
                                                                              context.getMaxPageSize(),
                                                                              auditLog);

        while (versionIterator.moreToReceive())
        {
            MemberElement nextElement = versionIterator.getNextMember();

            if ((nextElement != null) && (nextElement.getElement() != null) && (nextElement.getElement().getProperties() instanceof DeployedAnalyticsModelProperties deployedAnalyticsModelProperties))
            {
                /*
                 * Check that this is a model version.
                 */
                if (UnityCatalogDeployedImplementationType.OSS_UC_REGISTERED_MODEL_VERSION.getDeployedImplementationType().equals(deployedAnalyticsModelProperties.getDeployedImplementationType()))
                {
                    ModelVersionInfo modelVersionInfo = null;
                    Long             version          = this.getVersionNumber(deployedAnalyticsModelProperties.getVersionIdentifier());

                    if (version != null)
                    {
                        try
                        {
                            modelVersionInfo = this.completeInfo(ucConnector.getModelVersion(modelFullName, version));
                        }
                        catch (Exception missing)
                        {
                            // this is not necessarily an error
                        }
                    }

                    MemberAction memberAction = MemberAction.NO_ACTION;
                    if (modelVersionInfo == null)
                    {
                        memberAction = nextElement.getMemberAction(null, null);
                    }
                    else if (noMismatchInExternalIdentifier(modelVersionInfo.getId(), nextElement))
                    {
                        memberAction = nextElement.getMemberAction(this.getDateFromLong(modelVersionInfo.getCreated_at()),
                                                                   this.getDateFromLong(modelVersionInfo.getUpdated_at()));
                    }

                    this.takeAction(parentGUID, memberAction, nextElement, modelVersionInfo);
                }
            }
        }

        return versionIterator;
    }


    /**
     * Review all the versions of the registered model that are stored in UC.
     *
     * @param parentGUID unique identifier of the registered model
     * @param parentRelationshipTypeName relationship type between the registered model and its versions
     * @param relationshipProperties optional properties for the relationship
     * @param iterator  iterator
     *
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException security error
     * @throws ConnectorCheckedException logic error in properties
     */
    @Override
    protected void refreshUnityCatalog(String                     parentGUID,
                                       String                     parentRelationshipTypeName,
                                       RelationshipBeanProperties relationshipProperties,
                                       IntegrationIterator        iterator) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException,
                                                                                   ConnectorCheckedException
    {
        List<ModelVersionInfo> infoList = null;

        try
        {
            infoList = ucConnector.listModelVersions(modelFullName);
        }
        catch (Exception missing)
        {
            // the registered model is not (yet) in Unity Catalog, so it has no versions there
        }

        if (infoList != null)
        {
            for (ModelVersionInfo modelVersionInfo : infoList)
            {
                if (modelVersionInfo != null)
                {
                    this.completeInfo(modelVersionInfo);

                    if (ucFullNameToEgeriaGUID.get(modelVersionInfo.getFull_name()) == null)
                    {
                        MemberElement memberElement = iterator.getMemberByQualifiedName(this.getQualifiedName(modelVersionInfo.getFull_name()));
                        MemberAction  memberAction  = memberElement.getMemberAction(this.getDateFromLong(modelVersionInfo.getCreated_at()),
                                                                                    this.getDateFromLong(modelVersionInfo.getUpdated_at()));

                        if (noMismatchInExternalIdentifier(modelVersionInfo.getId(), memberElement))
                        {
                            this.takeAction(parentGUID, memberAction, memberElement, modelVersionInfo);
                        }
                    }
                }
            }
        }
    }


    /**
     * Unity Catalog returns neither a name nor a full name for a model version.  Fill them in, so that a
     * version can be handled in the same way as the other Unity Catalog elements: its name is its version number
     * and its full name is the full name of its registered model followed by the version number.
     *
     * @param modelVersionInfo description of the version from UC (may be null)
     * @return the same object
     */
    private ModelVersionInfo completeInfo(ModelVersionInfo modelVersionInfo)
    {
        if (modelVersionInfo != null)
        {
            modelVersionInfo.setName(Long.toString(modelVersionInfo.getVersion()));
            modelVersionInfo.setFull_name(modelFullName + "::" + modelVersionInfo.getVersion());
        }

        return modelVersionInfo;
    }


    /**
     * Convert the version identifier from an Egeria element into a Unity Catalog version number.
     *
     * @param versionIdentifier version identifier from Egeria
     * @return version number or null if the version identifier is not a number
     */
    private Long getVersionNumber(String versionIdentifier)
    {
        if (versionIdentifier != null)
        {
            try
            {
                return Long.parseLong(versionIdentifier.trim());
            }
            catch (NumberFormatException notANumber)
            {
                // a version created in Egeria that has not been given its number by Unity Catalog
            }
        }

        return null;
    }


    /**
     * Use the member action enum to request that the correct action is taken.
     *
     * @param modelGUID unique identifier of the registered model in Egeria
     * @param memberAction enum
     * @param memberElement element from egeria
     * @param modelVersionInfo element from UC
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException security error
     * @throws ConnectorCheckedException logic error in properties
     */
    private void takeAction(String           modelGUID,
                            MemberAction     memberAction,
                            MemberElement    memberElement,
                            ModelVersionInfo modelVersionInfo) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException,
                                                                      ConnectorCheckedException
    {
        switch (memberAction)
        {
            case CREATE_INSTANCE_IN_OPEN_METADATA -> this.createElementInEgeria(modelGUID, modelVersionInfo);
            case UPDATE_INSTANCE_IN_OPEN_METADATA -> this.updateElementInEgeria(modelVersionInfo, memberElement);
            case DELETE_INSTANCE_IN_OPEN_METADATA -> this.deleteElementInEgeria(memberElement);
            case CREATE_INSTANCE_IN_THIRD_PARTY   -> this.createElementInThirdParty(modelGUID, memberElement);
            case UPDATE_INSTANCE_IN_THIRD_PARTY   -> this.updateElementInThirdParty(modelVersionInfo, memberElement);
            case DELETE_INSTANCE_IN_THIRD_PARTY   -> this.deleteElementInThirdParty(modelVersionInfo);
        }
    }


    /**
     * Create a model version element in open metadata.
     *
     * @param modelGUID unique identifier of the registered model in Egeria
     * @param modelVersionInfo object from UC
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private void createElementInEgeria(String           modelGUID,
                                       ModelVersionInfo modelVersionInfo) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        TemplateOptions templateOptions = new TemplateOptions(assetClient.getMetadataSourceOptions());

        templateOptions.setAnchorGUID(schemaGUID);
        templateOptions.setIsOwnAnchor(false);
        templateOptions.setAnchorScopeGUIDs(super.buildAnchorScopeGUIDs(schemaGUID, modelGUID));

        templateOptions.setParentGUID(modelGUID);
        templateOptions.setParentAtEnd1(true);
        templateOptions.setParentRelationshipTypeName(OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);

        String ucModelVersionGUID = openMetadataStore.createMetadataElementFromTemplate(deployedImplementationType.getAssociatedTypeName(),
                                                                                        templateOptions,
                                                                                        templateGUID,
                                                                                        null,
                                                                                        null,
                                                                                        this.getPlaceholderProperties(modelVersionInfo),
                                                                                        null);

        super.addExternalIdentifier(ucModelVersionGUID,
                                    modelGUID,
                                    modelVersionInfo,
                                    modelVersionInfo.getSchema_name(),
                                    UnityCatalogPlaceholderProperty.MODEL_VERSION.getName(),
                                    ucElementTypeName,
                                    modelVersionInfo.getId(),
                                    PermittedSynchronization.FROM_THIRD_PARTY);

        ucFullNameToEgeriaGUID.put(modelVersionInfo.getFull_name(), ucModelVersionGUID);
    }


    /**
     * Using the information from UC, update the element in Egeria.
     *
     * @param modelVersionInfo info from UC
     * @param memberElement elements from Egeria
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private void updateElementInEgeria(ModelVersionInfo modelVersionInfo,
                                       MemberElement    memberElement) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        String egeriaModelVersionGUID = memberElement.getElement().getElementHeader().getGUID();

        UpdateOptions updateOptions = new UpdateOptions(assetClient.getUpdateOptions(true));

        openMetadataStore.updateMetadataElementInStore(egeriaModelVersionGUID,
                                                       updateOptions,
                                                       this.getElementProperties(modelVersionInfo));

        externalIdClient.confirmSynchronization(memberElement.getElement(), modelVersionInfo.getId());
    }


    /**
     * Create an equivalent version in UC.  Unity Catalog needs to know where the files for the version come from
     * (its source) and it allocates the version number.  The new version waits in Unity Catalog, in
     * PENDING_REGISTRATION status, for its files to be loaded and for it to be finalized.
     *
     * @param modelGUID unique identifier of the registered model in Egeria
     * @param memberElement elements from Egeria
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error or problem communicating with UC
     * @throws UserNotAuthorizedException authorization error
     * @throws ConnectorCheckedException logic error in properties
     */
    private void createElementInThirdParty(String        modelGUID,
                                           MemberElement memberElement) throws PropertyServerException,
                                                                               InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               ConnectorCheckedException
    {
        final String methodName = "createElementInThirdParty";

        String              egeriaModelVersionGUID = memberElement.getElement().getElementHeader().getGUID();
        Map<String, String> ucProperties           = super.getUCPropertiesFromMember(memberElement);
        String              source                 = null;
        String              runId                  = null;

        if (ucProperties != null)
        {
            source = ucProperties.get(UnityCatalogPlaceholderProperty.MODEL_VERSION_SOURCE.getName());
            runId  = ucProperties.get(UnityCatalogPlaceholderProperty.MODEL_VERSION_RUN_ID.getName());
        }

        if ((source == null) || (source.isBlank()))
        {
            logRecord(methodName,
                      UCAuditCode.MODEL_VERSION_NO_SOURCE.getMessageDefinition(connectorName,
                                                                               egeriaModelVersionGUID,
                                                                               modelFullName,
                                                                               UnityCatalogPlaceholderProperty.MODEL_VERSION_SOURCE.getName(),
                                                                               ucServerEndpoint));
            return;
        }

        ModelVersionProperties modelVersionProperties = new ModelVersionProperties();

        modelVersionProperties.setCatalog_name(catalogTargetName);
        modelVersionProperties.setSchema_name(ucConnector.getSchemaNameFromThreePartName(modelFullName));
        modelVersionProperties.setModel_name(ucConnector.getNameFromFullName(modelFullName));
        modelVersionProperties.setSource(source);
        modelVersionProperties.setRun_id(runId);
        modelVersionProperties.setComment(super.getUCCommentFomMember(memberElement));

        ModelVersionInfo modelVersionInfo = this.completeInfo(ucConnector.createModelVersion(modelVersionProperties));

        if (modelVersionInfo == null)
        {
            return;
        }

        /*
         * Unity Catalog has allocated the version number, so make sure the element in Egeria is using it.
         */
        openMetadataStore.updateMetadataElementInStore(egeriaModelVersionGUID,
                                                       new UpdateOptions(assetClient.getUpdateOptions(true)),
                                                       this.getElementProperties(this.getQualifiedName(modelVersionInfo.getFull_name()),
                                                                                 modelVersionInfo));

        if (memberElement.getExternalIdentifier() == null)
        {
            super.addExternalIdentifier(egeriaModelVersionGUID,
                                        modelGUID,
                                        modelVersionInfo,
                                        modelVersionInfo.getSchema_name(),
                                        UnityCatalogPlaceholderProperty.MODEL_VERSION.getName(),
                                        ucElementTypeName,
                                        modelVersionInfo.getId(),
                                        PermittedSynchronization.TO_THIRD_PARTY);
        }
        else
        {
            externalIdClient.confirmSynchronization(memberElement.getElement(), modelVersionInfo.getId());
        }

        ucFullNameToEgeriaGUID.put(modelVersionInfo.getFull_name(), egeriaModelVersionGUID);
    }


    /**
     * Update the element in Unity Catalog using the values from Egeria.  Only the comment of a version can change.
     *
     * @param modelVersionInfo info
     * @param memberElement elements from Egeria
     *
     * @throws InvalidParameterException bad call to Egeria
     * @throws UserNotAuthorizedException security problem
     * @throws PropertyServerException problem communicating with UC
     * @throws ConnectorCheckedException logic error in properties
     */
    private void updateElementInThirdParty(ModelVersionInfo modelVersionInfo,
                                           MemberElement    memberElement) throws PropertyServerException,
                                                                                  InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  ConnectorCheckedException
    {
        final String methodName = "updateElementInThirdParty";

        logRecord(methodName,
                  UCAuditCode.UC_ELEMENT_UPDATE.getMessageDefinition(connectorName,
                                                                     memberElement.getElement().getElementHeader().getGUID(),
                                                                     modelVersionInfo.getFull_name(),
                                                                     ucServerEndpoint));

        ucConnector.updateModelVersion(modelFullName, modelVersionInfo.getVersion(), super.getUCCommentFomMember(memberElement));

        externalIdClient.confirmSynchronization(memberElement.getElement(), modelVersionInfo.getId());
    }


    /**
     * Delete the model version from Unity Catalog.
     *
     * @param modelVersionInfo info object describing the element to delete.
     *
     * @throws PropertyServerException problem connecting to UC
     */
    private void deleteElementInThirdParty(ModelVersionInfo modelVersionInfo) throws PropertyServerException
    {
        final String methodName = "deleteElementInThirdParty";

        logRecord(methodName,
                  UCAuditCode.UC_ELEMENT_DELETE.getMessageDefinition(connectorName,
                                                                     modelVersionInfo.getFull_name(),
                                                                     ucServerEndpoint));

        ucConnector.deleteModelVersion(modelFullName, modelVersionInfo.getVersion());
    }


    /**
     * Return the template's placeholder properties populated with the info object's values.
     *
     * @param info object from UC
     * @return map of placeholder values
     */
    private Map<String, String> getPlaceholderProperties(ModelVersionInfo info)
    {
        Map<String, String> placeholderProperties = new HashMap<>();

        placeholderProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), ucServerEndpoint);
        placeholderProperties.put(UnityCatalogPlaceholderProperty.CATALOG_NAME.getName(), info.getCatalog_name());
        placeholderProperties.put(UnityCatalogPlaceholderProperty.SCHEMA_NAME.getName(), info.getSchema_name());
        placeholderProperties.put(UnityCatalogPlaceholderProperty.MODEL_NAME.getName(), info.getModel_name());
        placeholderProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION.getName(), Long.toString(info.getVersion()));
        placeholderProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_RUN_ID.getName(), info.getRun_id());
        placeholderProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_SOURCE.getName(), info.getSource());
        placeholderProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_STATUS.getName(), info.getStatus());
        placeholderProperties.put(UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getName(), info.getStorage_location());
        placeholderProperties.put(PlaceholderProperty.DESCRIPTION.getName(), info.getComment());
        placeholderProperties.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), Long.toString(info.getVersion()));

        return placeholderProperties;
    }


    /**
     * Set up the element properties for an asset from the info object.
     *
     * @param info  information extracted from UC
     *
     * @return element properties suitable for create or update
     */
    private ElementProperties getElementProperties(ModelVersionInfo info)
    {
        ElementProperties elementProperties = propertyHelper.addStringProperty(null,
                                                                               OpenMetadataProperty.DISPLAY_NAME.name,
                                                                               info.getModel_name() + "::" + info.getVersion());

        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                             OpenMetadataProperty.RESOURCE_NAME.name,
                                                             modelFullName);

        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                             OpenMetadataProperty.VERSION_IDENTIFIER.name,
                                                             Long.toString(info.getVersion()));

        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                             OpenMetadataProperty.DESCRIPTION.name,
                                                             info.getComment());

        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), ucServerEndpoint);

        if (info.getStatus() != null)
        {
            additionalProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_STATUS.getName(), info.getStatus());
        }
        if (info.getSource() != null)
        {
            additionalProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_SOURCE.getName(), info.getSource());
        }
        if (info.getRun_id() != null)
        {
            additionalProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_RUN_ID.getName(), info.getRun_id());
        }
        if (info.getStorage_location() != null)
        {
            additionalProperties.put(UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getName(), info.getStorage_location());
        }

        elementProperties = propertyHelper.addStringMapProperty(elementProperties,
                                                                OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                additionalProperties);

        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                             OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name,
                                                             UnityCatalogDeployedImplementationType.OSS_UC_REGISTERED_MODEL_VERSION.getDeployedImplementationType());

        return elementProperties;
    }


    /**
     * Set up the element properties from the info object and qualified name.
     *
     * @param qualifiedName calculated qualified name
     * @param info  information extracted from UC
     *
     * @return element properties suitable for create or update
     */
    private ElementProperties getElementProperties(String           qualifiedName,
                                                   ModelVersionInfo info)
    {
        ElementProperties elementProperties = this.getElementProperties(info);

        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                             OpenMetadataProperty.QUALIFIED_NAME.name,
                                                             qualifiedName);

        return elementProperties;
    }
}
