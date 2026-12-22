/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.unitycatalog.provision;

import org.odpi.openmetadata.adapters.connectors.controls.UnityCatalogDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogTemplateType;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.ffdc.UCErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.ffdc.UCAuditCode;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ResourceUse;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.PlaceholderPropertyType;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * ProvisionUnityCatalogGovernanceActionConnector creates a server and attaches it to an appropriate integration
 * connector (passed as an action target).
 */
public class ProvisionUnityCatalogGovernanceActionConnector extends GeneralGovernanceActionService
{
    /**
     * Default constructor
     */
    public ProvisionUnityCatalogGovernanceActionConnector()
    {
    }


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
     * This is a standard method from the Open Connector Framework (OCF) so
     * be sure to call super.start() at the start of your overriding version.
     *
     * @throws ConnectorCheckedException a problem within the governance action service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String methodName = "start";

        super.start();

        try
        {
            List<String>              outputGuards        = new ArrayList<>();
            List<NewActionTarget>     outputActionTargets = new ArrayList<>();
            CompletionStatus          completionStatus;
            AuditLogMessageDefinition messageDefinition;
            String                    deployedImplementationType;

            deployedImplementationType = super.getProperty(ProvisionUnityCatalogRequestParameter.TECHNOLOGY_TYPE.getName(), null);

            if (deployedImplementationType == null)
            {
                messageDefinition = UCAuditCode.NO_TECHNOLOGY_TYPE.getMessageDefinition(governanceServiceName);
                outputGuards.add(ProvisionUnityCatalogGuard.NO_TECHNOLOGY_TYPE.getName());
                completionStatus = ProvisionUnityCatalogGuard.NO_TECHNOLOGY_TYPE.getCompletionStatus();
            }
            else
            {
                String templateGUID = this.getTemplateGUID(deployedImplementationType);

                if (templateGUID == null)
                {
                    messageDefinition = UCAuditCode.INVALID_TECHNOLOGY_TYPE.getMessageDefinition(governanceServiceName, deployedImplementationType);
                    outputGuards.add(ProvisionUnityCatalogGuard.INVALID_TECHNOLOGY_TYPE.getName());
                    completionStatus = ProvisionUnityCatalogGuard.INVALID_TECHNOLOGY_TYPE.getCompletionStatus();
                }
                else
                {
                    List<String> missingPlaceholderVariables = this.getMissingPlaceholderVariables(deployedImplementationType);

                    if (missingPlaceholderVariables != null)
                    {
                        messageDefinition = UCAuditCode.MISSING_PLACEHOLDER_VALUES.getMessageDefinition(governanceServiceName,
                                                                                                        deployedImplementationType,
                                                                                                        missingPlaceholderVariables.toString());
                        outputGuards.add(ProvisionUnityCatalogGuard.MISSING_PLACEHOLDER_VALUES.getName());
                        completionStatus = ProvisionUnityCatalogGuard.MISSING_PLACEHOLDER_VALUES.getCompletionStatus();
                    }
                    else
                    {
                        String elementGUID = createNewElement(deployedImplementationType, templateGUID);

                        OpenMetadataElement serverElement = governanceContext.getOpenMetadataStore().getMetadataElementByGUID(elementGUID);

                        messageDefinition = UCAuditCode.NEW_ELEMENT_CREATED.getMessageDefinition(governanceServiceName,
                                                                                                 deployedImplementationType,
                                                                                                 propertyHelper.getStringProperty(governanceServiceName,
                                                                                                                                  OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                                                  serverElement.getElementProperties(),
                                                                                                                                  methodName),
                                                                                                 elementGUID);
                        NewActionTarget newActionTarget = new NewActionTarget();

                        newActionTarget.setActionTargetGUID(elementGUID);
                        newActionTarget.setActionTargetName(ActionTarget.NEW_ASSET.name);

                        outputActionTargets.add(newActionTarget);

                        completionStatus = ProvisionUnityCatalogGuard.SET_UP_COMPLETE.getCompletionStatus();
                        outputGuards.add(ProvisionUnityCatalogGuard.SET_UP_COMPLETE.getName());
                    }
                }
            }

            logRecord(methodName, messageDefinition);

            if (outputActionTargets.isEmpty())
            {
                outputActionTargets = null;
            }

            governanceContext.recordCompletionStatus(completionStatus, outputGuards, null, outputActionTargets, messageDefinition);
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(UCErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                      error.getClass().getName(),
                                                                                                      error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Retrieve the appropriate template for the deployed implementation type.  A null is returned if the
     * deployed implementation type is invalid.
     *
     * @param deployedImplementationType supplied deployed implementation type (aka technology type).
     * @return guid of the template to use, or null if the deployed implementation type is invalid
     */
    private String getTemplateGUID(String deployedImplementationType)
    {
        String templateGUID;

        if (UnityCatalogDeployedImplementationType.OSS_UC_CATALOG.getDeployedImplementationType().equals(deployedImplementationType))
        {
            templateGUID = UnityCatalogTemplateType.OSS_UC_CATALOG_TEMPLATE.getTemplateGUID();
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA.getDeployedImplementationType().equals(deployedImplementationType))
        {
            templateGUID = UnityCatalogTemplateType.OSS_UC_SCHEMA_TEMPLATE.getTemplateGUID();
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_VOLUME.getDeployedImplementationType().equals(deployedImplementationType))
        {
            templateGUID = UnityCatalogTemplateType.OSS_UC_VOLUME_TEMPLATE.getTemplateGUID();
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_FUNCTION.getDeployedImplementationType().equals(deployedImplementationType))
        {
            templateGUID = UnityCatalogTemplateType.OSS_UC_FUNCTION_TEMPLATE.getTemplateGUID();
        }
        else if ((UnityCatalogDeployedImplementationType.OSS_UC_TABLE.getDeployedImplementationType().equals(deployedImplementationType)))
        {
            templateGUID = UnityCatalogTemplateType.OSS_UC_TABLE_TEMPLATE.getTemplateGUID();
        }
        else
        {
            return null;
        }

        return super.getProperty(ProvisionUnityCatalogRequestParameter.TEMPLATE_GUID.getName(), templateGUID);
    }


    /**
     * Return the new element that will drive the provisioning of Unity Catalog.
     *
     * @param deployedImplementationType supplied deployed implementation type (aka technology type).
     * @param templateGUID unique identifier of the template to use
     *
     * @throws InvalidParameterException one of the parameters (probably templateGUID) is invalid - or missing
     * @throws PropertyServerException problem calling the access server
     * @throws UserNotAuthorizedException security problem
     * @return guid of the new element
     */
    private String createNewElement(String deployedImplementationType,
                                    String templateGUID) throws InvalidParameterException,
                                                                PropertyServerException,
                                                                UserNotAuthorizedException
    {
        if (UnityCatalogDeployedImplementationType.OSS_UC_CATALOG.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return createNewCatalog(templateGUID);
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return createNewSchema(templateGUID);
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_VOLUME.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return createNewSchemaResource(templateGUID, UnityCatalogDeployedImplementationType.OSS_UC_VOLUME.getAssociatedTypeName());
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_FUNCTION.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return createNewSchemaResource(templateGUID, UnityCatalogDeployedImplementationType.OSS_UC_FUNCTION.getAssociatedTypeName());
        }
        else if ((UnityCatalogDeployedImplementationType.OSS_UC_TABLE.getDeployedImplementationType().equals(deployedImplementationType)))
        {
            return createNewSchemaResource(templateGUID, UnityCatalogDeployedImplementationType.OSS_UC_TABLE.getAssociatedTypeName());
        }

       return null;
    }


    /**
     * Create a new Unity Catalog Catalog element.  The catalog is anchored to the server, but it is linked to the
     * server's data access manager because that is where the server synchronizer looks for catalogs to create
     * in Unity Catalog.
     *
     * @param templateGUID unique identifier of the template
     * @return unique identifier of the new element
     * @throws InvalidParameterException one of the parameters (probably templateGUID) is invalid - or missing
     * @throws PropertyServerException problem calling the access server
     * @throws UserNotAuthorizedException security problem
     */
    private String createNewCatalog(String templateGUID) throws InvalidParameterException,
                                                                PropertyServerException,
                                                                UserNotAuthorizedException
    {
        String serverQualifiedName   = getProperty(UnityCatalogPlaceholderProperty.SERVER_QUALIFIED_NAME.getName(), null);
        String serverGUID            = this.getServerAnchorGUID(serverQualifiedName);
        String dataAccessManagerGUID = this.getDataAccessManagerGUID(serverGUID, serverQualifiedName);

        return governanceContext.getOpenMetadataStore().getMetadataElementFromTemplate(UnityCatalogDeployedImplementationType.OSS_UC_CATALOG.getAssociatedTypeName(),
                                                                                       serverGUID,
                                                                                       false,
                                                                                       null,
                                                                                       null,
                                                                                       null,
                                                                                       templateGUID,
                                                                                       null,
                                                                                       null,
                                                                                       governanceContext.getRequestParameters(),
                                                                                       dataAccessManagerGUID,
                                                                                       OpenMetadataType.RESOURCE_LIST_RELATIONSHIP.typeName,
                                                                                       propertyHelper.addStringProperty(null,
                                                                                                                        OpenMetadataProperty.RESOURCE_USE.name,
                                                                                                                        ResourceUse.CATALOG_RESOURCE.getResourceUse()),
                                                                                       true);
    }


    /**
     * Create a new Unity Catalog Schema element,
     *
     * @param templateGUID unique identifier of the template
     * @return unique identifier of the new element
     * @throws InvalidParameterException one of the parameters (probably templateGUID) is invalid - or missing
     * @throws PropertyServerException problem calling the access server
     * @throws UserNotAuthorizedException security problem
     */
    private String createNewSchema(String templateGUID) throws InvalidParameterException,
                                                                PropertyServerException,
                                                                UserNotAuthorizedException
    {
        String serverNetworkAddress = super.getProperty(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), null);
        String catalogName = super.getProperty(UnityCatalogPlaceholderProperty.CATALOG_NAME.getName(), null);
        String catalogGUID = this.getCatalogAnchorGUID(serverNetworkAddress, catalogName);

        MetadataSourceOptions metadataSourceOptions = governanceContext.getOpenMetadataStore().getMetadataSourceOptions();

        this.setOwner(metadataSourceOptions, catalogGUID);

        TemplateOptions templateOptions = new TemplateOptions(metadataSourceOptions);

        templateOptions.setAnchorGUID(catalogGUID);
        templateOptions.setIsOwnAnchor(false);
        templateOptions.setAnchorScopeGUIDs(Collections.singletonList(catalogGUID));
        templateOptions.setParentGUID(catalogGUID);
        templateOptions.setParentAtEnd1(true);
        templateOptions.setParentRelationshipTypeName(OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName);

        return governanceContext.getOpenMetadataStore().createMetadataElementFromTemplate(UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA.getAssociatedTypeName(),
                                                                                          templateOptions,
                                                                                          templateGUID,
                                                                                          null,
                                                                                          null,
                                                                                          governanceContext.getRequestParameters(),
                                                                                          null);
    }



    /**
     * Create a new Unity Catalog element for either a volume, table or function,
     *
     * @param templateGUID unique identifier of the template
     * @param openMetadataTypeName type
     * @return unique identifier of the new element
     * @throws InvalidParameterException one of the parameters (probably templateGUID) is invalid - or missing
     * @throws PropertyServerException problem calling the access server
     * @throws UserNotAuthorizedException security problem
     */
    private String createNewSchemaResource(String templateGUID,
                                           String openMetadataTypeName) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        String serverNetworkAddress = super.getProperty(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), null);
        String catalogName = super.getProperty(UnityCatalogPlaceholderProperty.CATALOG_NAME.getName(), null);
        String catalogGUID = this.getCatalogAnchorGUID(serverNetworkAddress, catalogName);
        String schemaGUID = this.getSchemaParentGUID(serverNetworkAddress,
                                                     catalogName,
                                                     super.getProperty(UnityCatalogPlaceholderProperty.SCHEMA_NAME.getName(), null));

        MakeAnchorOptions makeAnchorOptions = new MakeAnchorOptions(governanceContext.getOpenMetadataStore().getMetadataSourceOptions());

        this.setOwner(makeAnchorOptions, catalogGUID);

        TemplateOptions templateOptions = new TemplateOptions(makeAnchorOptions);

        templateOptions.setAllowRetrieve(true);
        templateOptions.setAnchorGUID(schemaGUID);
        templateOptions.setIsOwnAnchor(false);
        templateOptions.setAnchorScopeGUIDs(Collections.singletonList(catalogGUID));
        templateOptions.setParentGUID(schemaGUID);
        templateOptions.setParentAtEnd1(true);
        templateOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);

        String elementGUID = governanceContext.getOpenMetadataStore().createMetadataElementFromTemplate(openMetadataTypeName,
                                                                                                        templateOptions,
                                                                                                        templateGUID,
                                                                                                        null,
                                                                                                        null,
                                                                                                        governanceContext.getRequestParameters(),
                                                                                                        null);

        String rootSchemaTypeQualifiedName = this.getProperty(PlaceholderProperty.ROOT_SCHEMA_TYPE_QUALIFIED_NAME.getName(), null);

        if (rootSchemaTypeQualifiedName != null)
        {
            String rootSchemaTypeGUID = governanceContext.getOpenMetadataStore().getMetadataElementGUIDByUniqueName(rootSchemaTypeQualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name);

            if (rootSchemaTypeGUID != null)
            {
                governanceContext.getOpenMetadataStore().createRelatedElementsInStore(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                                                                                      elementGUID,
                                                                                      rootSchemaTypeGUID,
                                                                                      makeAnchorOptions,
                                                                                      null);
            }
        }

        return elementGUID;
    }


    /**
     * Validate that all the necessary placeholder properties have been supplied.
     *
     * @param deployedImplementationType supplied deployed implementation type (aka technology type).
     * @return list of missing placeholder properties or null
     * @throws ConnectorCheckedException unsupported deployedImplementationType
     */
    private List<String> getMissingPlaceholderVariables(String deployedImplementationType) throws ConnectorCheckedException
    {
        final String methodName = "getMissingPlaceholderVariables";

        if (UnityCatalogDeployedImplementationType.OSS_UC_CATALOG.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return getMissingPlaceholderVariables(UnityCatalogPlaceholderProperty.getCatalogPlaceholderPropertyTypes());
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return getMissingPlaceholderVariables(UnityCatalogPlaceholderProperty.getSchemaPlaceholderPropertyTypes());
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_VOLUME.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return getMissingPlaceholderVariables(UnityCatalogPlaceholderProperty.getVolumePlaceholderPropertyTypes());
        }
        else if (UnityCatalogDeployedImplementationType.OSS_UC_FUNCTION.getDeployedImplementationType().equals(deployedImplementationType))
        {
            return getMissingPlaceholderVariables(UnityCatalogPlaceholderProperty.getFunctionPlaceholderPropertyTypes());
        }
        else if ((UnityCatalogDeployedImplementationType.OSS_UC_TABLE.getDeployedImplementationType().equals(deployedImplementationType)))
        {
            return getMissingPlaceholderVariables(UnityCatalogPlaceholderProperty.getTablePlaceholderPropertyTypes());
        }

        throw new ConnectorCheckedException(UCErrorCode.LOGIC_ERROR.getMessageDefinition(governanceServiceName, methodName, deployedImplementationType),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * Validate that all the necessary placeholder properties have been supplied.
     *
     * @param expectedPlaceholders list of expected placeholders
     * @return list of missing placeholders or null
     */
    private List<String> getMissingPlaceholderVariables(List<PlaceholderPropertyType> expectedPlaceholders)
    {
        List<String> missingPlaceholderValues = new ArrayList<>();
        for (PlaceholderPropertyType placeholderPropertyType : expectedPlaceholders)
        {
            if (! governanceContext.getRequestParameters().containsKey(placeholderPropertyType.getName()))
            {
                missingPlaceholderValues.add(placeholderPropertyType.getName());
            }
        }

        if (missingPlaceholderValues.isEmpty())
        {
            return null;
        }

        return missingPlaceholderValues;
    }


    /**
     * Return the GUID of the server.
     *
     * @param serverQualifiedName unique name
     * @return unique identifier of the server
     * @throws InvalidParameterException bad name
     * @throws PropertyServerException access server in trouble
     * @throws UserNotAuthorizedException security problem
     */
    private String getServerAnchorGUID(String serverQualifiedName) throws InvalidParameterException, PropertyServerException, UserNotAuthorizedException
    {
        return governanceContext.getOpenMetadataStore().getMetadataElementGUIDByUniqueName(serverQualifiedName,
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name);
    }


    /**
     * Return the GUID of the server's data access manager.  This is the software capability that the server
     * synchronizer links catalogs to.  The synchronizer creates it when it first works with the server, so it is
     * missing if the catalog is provisioned before then.  In that case it is created here, in the same way, and
     * the synchronizer picks it up when it starts.
     *
     * @param serverGUID unique identifier of the server
     * @param serverQualifiedName unique name of the server
     * @return unique identifier of the data access manager
     * @throws InvalidParameterException bad name
     * @throws PropertyServerException access server in trouble
     * @throws UserNotAuthorizedException security problem
     */
    private String getDataAccessManagerGUID(String serverGUID,
                                            String serverQualifiedName) throws InvalidParameterException, PropertyServerException, UserNotAuthorizedException
    {
        OpenMetadataStore openMetadataStore = governanceContext.getOpenMetadataStore();

        OpenMetadataElement dataAccessManager = this.getRelatedElement(serverGUID,
                                                                       OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName,
                                                                       OpenMetadataType.DATA_ACCESS_MANAGER.typeName);

        if (dataAccessManager != null)
        {
            return dataAccessManager.getElementGUID();
        }

        NewElementOptions newElementOptions = new NewElementOptions(openMetadataStore.getMetadataSourceOptions());

        newElementOptions.setIsOwnAnchor(false);
        newElementOptions.setAnchorGUID(serverGUID);
        newElementOptions.setParentGUID(serverGUID);
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName);

        ElementProperties elementProperties = propertyHelper.addStringProperty(null,
                                                                               OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                               serverQualifiedName + "_" + OpenMetadataType.DATA_ACCESS_MANAGER.typeName);

        elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                             OpenMetadataProperty.DISPLAY_NAME.name,
                                                             "Asset Manager for " + serverQualifiedName);

        return openMetadataStore.createMetadataElementInStore(OpenMetadataType.DATA_ACCESS_MANAGER.typeName,
                                                              newElementOptions,
                                                              null,
                                                              new NewElementProperties(elementProperties),
                                                              null);
    }


    /**
     * Retrieve the unique identifier of the associated catalog.
     *
     * @param serverNetworkAddress location of the server
     * @param catalogName name of associated catalog
     * @return string guid
     * @throws InvalidParameterException bad name
     * @throws PropertyServerException access server in trouble
     * @throws UserNotAuthorizedException security problem
     */
    private String getCatalogAnchorGUID(String serverNetworkAddress,
                                        String catalogName) throws InvalidParameterException, PropertyServerException, UserNotAuthorizedException
    {
        return governanceContext.getOpenMetadataStore().getMetadataElementGUIDByUniqueName(UnityCatalogDeployedImplementationType.OSS_UC_CATALOG.getDeployedImplementationType() + "::" + serverNetworkAddress + "::" + catalogName,
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name);
    }


    /**
     * Retrieve the unique identifier of the associated schema.
     *
     * @param serverNetworkAddress location of the server
     * @param catalogName name of associated catalog
     * @param schemaName nme of associated schema
     * @return string guid
     * @throws InvalidParameterException bad name
     * @throws PropertyServerException access server in trouble
     * @throws UserNotAuthorizedException security problem
     */
    private String getSchemaParentGUID(String serverNetworkAddress,
                                       String catalogName,
                                       String schemaName) throws InvalidParameterException, PropertyServerException, UserNotAuthorizedException
    {
        return governanceContext.getOpenMetadataStore().getMetadataElementGUIDByUniqueName(UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA.getDeployedImplementationType() + "::" + serverNetworkAddress + "::" + catalogName + "." + schemaName,
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name);
    }


    /**
     * Set up the owner of the elements created inside a catalog.  This is the metadata collection of the catalog's
     * server, because that is the owner the synchronizers use, and an element can only be changed by its owner.
     * The server synchronizer creates the metadata collection when it first works with the server.  Before then
     * there is no owner to set, and the new element belongs to the local cohort, which the synchronizers can
     * also change.
     *
     * @param metadataSourceOptions options to update
     * @param catalogGUID unique identifier of the catalog - it is anchored to its server
     * @throws InvalidParameterException bad name
     * @throws PropertyServerException access server in trouble
     * @throws UserNotAuthorizedException security problem
     */
    private void setOwner(MetadataSourceOptions metadataSourceOptions,
                          String                catalogGUID) throws InvalidParameterException, PropertyServerException, UserNotAuthorizedException
    {
        final String methodName = "setOwner";

        OpenMetadataElement    catalog = governanceContext.getOpenMetadataStore().getMetadataElementByGUID(catalogGUID);
        AttachedClassification anchors = propertyHelper.getClassification(catalog, OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);

        if (anchors == null)
        {
            return;
        }

        String serverGUID = propertyHelper.getStringProperty(governanceServiceName,
                                                             OpenMetadataProperty.ANCHOR_GUID.name,
                                                             anchors.getClassificationProperties(),
                                                             methodName);

        if (serverGUID == null)
        {
            return;
        }

        OpenMetadataElement inventoryCatalog = this.getRelatedElement(serverGUID,
                                                                      OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName,
                                                                      OpenMetadataType.INVENTORY_CATALOG.typeName);

        if (inventoryCatalog == null)
        {
            return;
        }

        OpenMetadataElement metadataCollection = this.getRelatedElement(inventoryCatalog.getElementGUID(),
                                                                        OpenMetadataType.CAPABILITY_ASSET_USE_RELATIONSHIP.typeName,
                                                                        OpenMetadataType.METADATA_COLLECTION.typeName);

        if (metadataCollection != null)
        {
            metadataSourceOptions.setExternalSourceGUID(propertyHelper.getStringProperty(governanceServiceName,
                                                                                         OpenMetadataProperty.MANAGED_METADATA_COLLECTION_ID.name,
                                                                                         metadataCollection.getElementProperties(),
                                                                                         methodName));
            metadataSourceOptions.setExternalSourceName(propertyHelper.getStringProperty(governanceServiceName,
                                                                                         OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                         metadataCollection.getElementProperties(),
                                                                                         methodName));
        }
    }


    /**
     * Return the first element of the requested type that is at end 2 of a relationship from the starting element.
     *
     * @param startingGUID unique identifier of the element at end 1
     * @param relationshipTypeName type of relationship to follow
     * @param elementTypeName type of element to look for
     * @return matching element or null
     * @throws InvalidParameterException bad name
     * @throws PropertyServerException access server in trouble
     * @throws UserNotAuthorizedException security problem
     */
    private OpenMetadataElement getRelatedElement(String startingGUID,
                                                  String relationshipTypeName,
                                                  String elementTypeName) throws InvalidParameterException, PropertyServerException, UserNotAuthorizedException
    {
        OpenMetadataStore openMetadataStore = governanceContext.getOpenMetadataStore();

        int pageSize  = governanceContext.getMaxPageSize();
        int startFrom = 0;

        RelatedMetadataElementList relatedElements = openMetadataStore.getRelatedMetadataElements(startingGUID, 1, relationshipTypeName, startFrom, pageSize);

        while ((relatedElements != null) && (relatedElements.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
            {
                if ((relatedElement != null) && (propertyHelper.isTypeOf(relatedElement.getElement(), elementTypeName)))
                {
                    return relatedElement.getElement();
                }
            }

            if (pageSize == 0)
            {
                break;
            }

            startFrom = startFrom + pageSize;

            relatedElements = openMetadataStore.getRelatedMetadataElements(startingGUID, 1, relationshipTypeName, startFrom, pageSize);
        }

        return null;
    }
}
