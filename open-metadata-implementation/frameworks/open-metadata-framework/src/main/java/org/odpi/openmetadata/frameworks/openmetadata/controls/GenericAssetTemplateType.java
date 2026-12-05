/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.controls;

import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.PlaceholderPropertyType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ReplacementAttributeType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.TemplateType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.List;

/**
 * GenericAssetTemplateType identifies the catalog templates supplied in the core content pack for generic assets -
 * those that are not tied to a particular technology.  It holds the unique identifier and placeholders of each
 * template so that tools such as Dr.Egeria can find and fill them in.  The templates themselves are built by the
 * core content pack alongside the technology-specific templates of the same kind: the server and platform
 * templates create the asset with a software capability, an endpoint and a connection (like the PostgreSQL Server
 * template); the data set template is built like the other data set templates; and the remaining templates create
 * the asset with, where it can be called, an endpoint and a connection (like the PostgreSQL Database template).
 * Each template is linked to its technology type through the CatalogTemplate relationship.
 */
public enum GenericAssetTemplateType implements TemplateDefinition
{
    /**
     * Create a SoftwareServer asset.
     */
    SOFTWARE_SERVER_TEMPLATE("98425c04-6a62-4c3f-b961-d112764cd601",
                             DeployedImplementationType.SOFTWARE_SERVER,
                             OpenMetadataType.SOFTWARE_SERVER.typeName,
                             getServerPlaceholderPropertyTypes()),

    /**
     * Create a SoftwareServerPlatform asset.
     */
    SOFTWARE_PLATFORM_TEMPLATE("3c41b2d8-4058-4b14-9946-4202aa86f2b8",
                               DeployedImplementationType.SOFTWARE_PLATFORM,
                               OpenMetadataType.SOFTWARE_SERVER_PLATFORM.typeName,
                               getServerPlaceholderPropertyTypes()),

    /**
     * Create a DataSet asset.
     */
    DATA_SET_TEMPLATE("2a109383-5af5-4be7-934b-cacaad03b3fb",
                      DeployedImplementationType.DATA_SET,
                      OpenMetadataType.DATA_SET.typeName,
                      PlaceholderProperty.getDataSetPlaceholderPropertyTypes()),

    /**
     * Create a DataStore asset.
     */
    DATA_STORE_TEMPLATE("485b0be5-60f6-4a2e-9eca-5c5f4bbc152d",
                        DeployedImplementationType.DATA_STORE,
                        OpenMetadataType.DATA_STORE.typeName,
                        getConnectedAssetPlaceholderPropertyTypes()),

    /**
     * Create a RelationalDatabase asset.
     */
    RELATIONAL_DATABASE_TEMPLATE("9718b033-ffb8-4f66-b026-bfbaae07f502",
                                 DeployedImplementationType.RELATIONAL_DATABASE,
                                 OpenMetadataType.RELATIONAL_DATABASE.typeName,
                                 getConnectedAssetPlaceholderPropertyTypes()),

    /**
     * Create a DataFeed asset.
     */
    DATA_FEED_TEMPLATE("1cfbef30-2b1d-4529-af92-583f7e2ccec6",
                       DeployedImplementationType.DATA_FEED,
                       OpenMetadataType.DATA_FEED.typeName,
                       getConnectedAssetPlaceholderPropertyTypes()),

    /**
     * Create a DataValue asset.
     */
    DATA_VALUE_TEMPLATE("eabea9a0-d4e8-4864-bac8-21e765592c49",
                        DeployedImplementationType.DATA_VALUE,
                        OpenMetadataType.DATA_VALUE.typeName,
                        getAssetPlaceholderPropertyTypes()),

    /**
     * Create a DeployedSoftwareComponent asset.
     */
    DEPLOYED_SOFTWARE_COMPONENT_TEMPLATE("4a18f6b5-7d74-44de-be88-a464e0fb28d5",
                                         DeployedImplementationType.SOFTWARE_COMPONENT,
                                         OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName,
                                         getConnectedAssetPlaceholderPropertyTypes()),

    /**
     * Create a DeployedAPI asset.
     */
    DEPLOYED_API_TEMPLATE("5f525028-85ab-4393-ab02-bcfd65c90756",
                          DeployedImplementationType.DEPLOYED_API,
                          OpenMetadataType.DEPLOYED_API.typeName,
                          getConnectedAssetPlaceholderPropertyTypes()),

    /**
     * Create a DeployedAnalyticsModel asset.
     */
    ANALYTIC_MODEL_TEMPLATE("004875c3-71e3-4d13-a2c0-735c9baa7bff",
                            DeployedImplementationType.ANALYTIC_MODEL,
                            OpenMetadataType.DEPLOYED_ANALYTICS_MODEL.typeName,
                            getConnectedAssetPlaceholderPropertyTypes()),

    /**
     * Create an AnalyticsModelRun asset.
     */
    ANALYTIC_MODEL_RUN_TEMPLATE("fda6083f-2ff3-48cb-b726-65d34d83bb0b",
                                DeployedImplementationType.ANALYTIC_MODEL_RUN,
                                OpenMetadataType.ANALYTICS_MODEL_RUN.typeName,
                                getAssetPlaceholderPropertyTypes()),

    ;


    /**
     * Unique identifier of the template.
     */
    private final String templateGUID;

    /**
     * Technology type that the template is linked to.
     */
    private final DeployedImplementationTypeDefinition deployedImplementationType;

    /**
     * Open metadata type name of the asset that the template creates.
     */
    private final String typeName;

    /**
     * Placeholders that the template uses.
     */
    private final List<PlaceholderPropertyType> placeholderPropertyTypes;


    /**
     * Constructor for Enum
     *
     * @param templateGUID unique identifier of the template
     * @param deployedImplementationType technology type for the asset
     * @param typeName open metadata type name of the asset
     * @param placeholderPropertyTypes placeholders that the template uses
     */
    GenericAssetTemplateType(String                               templateGUID,
                             DeployedImplementationTypeDefinition deployedImplementationType,
                             String                               typeName,
                             List<PlaceholderPropertyType>        placeholderPropertyTypes)
    {
        this.templateGUID               = templateGUID;
        this.deployedImplementationType = deployedImplementationType;
        this.typeName                   = typeName;
        this.placeholderPropertyTypes   = placeholderPropertyTypes;
    }


    /**
     * Return the placeholders of a server or platform template.  The server name is its display name, the
     * capability name names its software capability, and the network address, user identifier and secrets store
     * fill in its endpoint and connection.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getServerPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.SERVER_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.RESOURCE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.NETWORK_ADDRESS.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.CAPABILITY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.CONNECTION_USER_ID.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SECRETS_STORE.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Return the placeholders of a template for an asset that is described but not called through a connection.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getAssetPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.RESOURCE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.NAMESPACE_PATH.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Return the placeholders of a template for an asset that is reached through an endpoint and a connection.
     * The network address fills in the endpoint, and the secrets store and collection fill in the connection's
     * embedded secrets store connection.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getConnectedAssetPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = getAssetPlaceholderPropertyTypes();

        placeholderPropertyTypes.add(PlaceholderProperty.NETWORK_ADDRESS.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SECRETS_STORE.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Return the unique identifier of the template.
     *
     * @return guid
     */
    @Override
    public String getTemplateGUID()
    {
        return templateGUID;
    }


    /**
     * Return the name of the template - this is the name of its technology type.
     *
     * @return name
     */
    @Override
    public String getTemplateName()
    {
        return deployedImplementationType.getDeployedImplementationType();
    }


    /**
     * Return the description of the template.
     *
     * @return description
     */
    @Override
    public String getTemplateDescription()
    {
        return "Create a " + typeName + " asset with technology type " + deployedImplementationType.getDeployedImplementationType() + ".";
    }


    /**
     * Return the version identifier for the template classification.
     *
     * @return string
     */
    @Override
    public String getTemplateVersionIdentifier()
    {
        return "6.4-SNAPSHOT";
    }


    /**
     * Return the supported deployed implementation for this template.
     *
     * @return enum
     */
    @Override
    public DeployedImplementationTypeDefinition getDeployedImplementationType()
    {
        return deployedImplementationType;
    }


    /**
     * Return the value to use in the element that describes its version.
     *
     * @return version identifier placeholder
     */
    @Override
    public String getElementVersionIdentifier()
    {
        return PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder();
    }


    /**
     * Return the list of placeholders supported by this template.
     *
     * @return list of placeholder types
     */
    @Override
    public List<PlaceholderPropertyType> getPlaceholders()
    {
        return placeholderPropertyTypes;
    }


    /**
     * Return the list of attributes that should be supplied by the caller using this template.
     *
     * @return list of replacement attributes
     */
    @Override
    public List<ReplacementAttributeType> getReplacementAttributes()
    {
        return null;
    }


    /**
     * Return the open metadata type name of the asset that the template creates.
     *
     * @return open metadata type name
     */
    public String getTypeName()
    {
        return typeName;
    }


    /**
     * Return all the template types defined by this enum.
     *
     * @return list of catalog template type
     */
    public static List<TemplateType> getTemplateTypes()
    {
        List<TemplateType> templateTypes = new ArrayList<>();

        for (GenericAssetTemplateType templateTypeEnum : GenericAssetTemplateType.values())
        {
            templateTypes.add(templateTypeEnum.getTemplateType());
        }

        return templateTypes;
    }


    /**
     * Return the catalog template type for a specific catalog template enum.
     *
     * @return catalog template type
     */
    public TemplateType getTemplateType()
    {
        TemplateType templateType = new TemplateType();

        templateType.setName(getTemplateName());
        templateType.setOpenMetadataTypeName(typeName);
        templateType.setDescription(getTemplateDescription());
        templateType.setRequired(false);
        templateType.setDefaultTemplateGUID(templateGUID);

        return templateType;
    }


    /**
     * JSON-style toString
     *
     * @return return string containing the property names and values
     */
    @Override
    public String toString()
    {
        return "GenericAssetTemplateType{templateName='" + getTemplateName() + "'}";
    }
}
