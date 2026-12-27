/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.client;

import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.ffdc.rest.*;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.openmetadata.builders.OpenMetadataElementBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.builders.OpenMetadataRelationshipBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.converters.SpecificationPropertyConverter;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.translations.TranslationDetailProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.SpecificationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.rest.OMFRESTClient;
import org.odpi.openmetadata.frameworkservices.omf.ffdc.OMFServicesErrorCode;
import org.odpi.openmetadata.frameworkservices.omf.rest.*;

import java.util.*;

/**
 * OpenMetadataClientBase provides an interface to the open metadata store.  This is part of the Open Metadata Framework (OMF)
 * and provides a comprehensive interface for working with all types of metadata, subject to the user's (and this OMAS's) security permissions.
 * The interface supports search, maintenance of metadata elements, classifications and relationships plus the ability to raise incident reports
 * and todos along with the ability to work with metadata valid values and translations.
 */
public abstract class OpenMetadataClientBase extends OpenMetadataClient
{
    private   final OMFRESTClient restClient;               /* Initialized in constructor */

    protected final InvalidParameterHandler invalidParameterHandler = new InvalidParameterHandler();

    protected final OpenMetadataElementBuilder      elementBuilder      = new OpenMetadataElementBuilder();
    protected final OpenMetadataRelationshipBuilder relationshipBuilder = new OpenMetadataRelationshipBuilder();

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Create a new client that passes a bearer token in each HTTP request.  This is based on the
     * userId/password of the calling server.  The end user's userId is sent on each request.
     *
     * @param serverName            name of the server to connect to
     * @param serverPlatformURLRoot the network address of the server running the OMAS REST services
     * @param secretsStoreProvider secrets store connector for bearer token
     * @param secretsStoreLocation secrets store location for bearer token
     * @param secretsStoreCollection secrets store collection for bearer token
     * @param maxPageSize maximum value allowed for page size
     * @param auditLog logging destination
     *
     * @throws InvalidParameterException a problem creating the client-side components to issue any
     *                                   REST API calls.
     */
    public OpenMetadataClientBase(String   serverName,
                                  String   serverPlatformURLRoot,
                                  String   secretsStoreProvider,
                                  String   secretsStoreLocation,
                                  String   secretsStoreCollection,
                                  int      maxPageSize,
                                  AuditLog auditLog) throws InvalidParameterException
    {
        super(serverName, serverPlatformURLRoot);

        final String methodName = "Constructor (with security)";

        this.invalidParameterHandler.setMaxPagingSize(maxPageSize);
        this.invalidParameterHandler.validateOMAGServerPlatformURL(serverPlatformURLRoot, serverName, methodName);

        this.restClient = new OMFRESTClient(serverName, serverPlatformURLRoot, secretsStoreProvider, secretsStoreLocation, secretsStoreCollection, auditLog);
    }


    /**
     * Create a new client that passes a bearer token in each HTTP request.  This is based on the
     * userId/password of the calling server.  The end user's userId is sent on each request.
     *
     * @param serverName            name of the server to connect to
     * @param serverPlatformURLRoot the network address of the server running the OMAS REST services
     * @param secretsStoreConnectorMap connectors to secrets stores
     * @param maxPageSize maximum value allowed for page size
     * @param auditLog logging destination
     *
     * @throws InvalidParameterException a problem creating the client-side components to issue any
     *                                   REST API calls.
     */
    public OpenMetadataClientBase(String                             serverName,
                                  String                             serverPlatformURLRoot,
                                  Map<String, SecretsStoreConnector> secretsStoreConnectorMap,
                                  int                                maxPageSize,
                                  AuditLog                           auditLog) throws InvalidParameterException
    {
        super(serverName, serverPlatformURLRoot);

        final String methodName = "Constructor (with security)";

        this.invalidParameterHandler.setMaxPagingSize(maxPageSize);
        this.invalidParameterHandler.validateOMAGServerPlatformURL(serverPlatformURLRoot, serverName, methodName);

        this.restClient = new OMFRESTClient(serverName, serverPlatformURLRoot, secretsStoreConnectorMap, auditLog);
    }


    /**
     * Set the max page size.
     *
     * @param maxPageSize pre-initialized parameter limit
     */
    public void setMaxPageSize(int maxPageSize)
    {
        invalidParameterHandler.setMaxPagingSize(maxPageSize);
    }


    /**
     * Get the maximum paging size.
     *
     * @return maxPagingSize new value
     */
    @Override
    public int getMaxPagingSize() { return  invalidParameterHandler.getMaxPagingSize(); }


    /**
     * Returns the list of different types of metadata organized into two groups.  The first are the
     * attribute type definitions (AttributeTypeDefs).  These provide types for properties in full
     * type definitions.  Full type definitions (TypeDefs) describe types for entities, relationships
     * and classifications.
     *
     * @param userId unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     *
     * @return TypeDefGallery  List of different categories of type definitions.
     *
     * @throws InvalidParameterException  the userId is null
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDefGallery getAllTypes(String  userId,
                                                  boolean getInheritedAttributes,
                                                  boolean getRelationshipAttributes) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName  = "getAllTypes";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types?getInheritedAttributes={2}&getRelationshipAttributes={3}";

        invalidParameterHandler.validateUserId(userId, methodName);

        TypeDefGalleryResponse restResult = restClient.callTypeDefGalleryGetRESTCall(methodName,
                                                                                     urlTemplate,
                                                                                     serverName,
                                                                                     userId,
                                                                                     getInheritedAttributes,
                                                                                     getRelationshipAttributes);

        if (restResult != null)
        {
            OpenMetadataTypeDefGallery gallery = new OpenMetadataTypeDefGallery();

            gallery.setTypeDefs(restResult.getTypeDefs());
            gallery.setAttributeTypeDefs(restResult.getAttributeTypeDefs());

            return gallery;
        }

        return null;
    }


    /**
     * Returns all the TypeDefs for a specific category.
     *
     * @param userId   unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param category enum value for the category of TypeDef to return.
     *
     * @return TypeDefs list.
     *
     * @throws InvalidParameterException  the TypeDefCategory is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public TypeDefList findTypeDefsByCategory(String                      userId,
                                              boolean                     getInheritedAttributes,
                                              boolean                     getRelationshipAttributes,
                                              OpenMetadataTypeDefCategory category) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName  = "findTypeDefsByCategory";
        final String categoryParameterName  = "category";
        final String entityURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/entity-defs?getInheritedAttributes={2}&getRelationshipAttributes={3}";
        final String relationshipURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/relationship-defs?getInheritedAttributes={2}&getRelationshipAttributes={3}";
        final String classificationURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/classification-defs?getInheritedAttributes={2}&getRelationshipAttributes={3}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateEnum(category, categoryParameterName, methodName);

        String urlTemplate = entityURLTemplate;

        if (category == OpenMetadataTypeDefCategory.CLASSIFICATION_DEF)
        {
            urlTemplate = classificationURLTemplate;
        }
        else if (category == OpenMetadataTypeDefCategory.RELATIONSHIP_DEF)
        {
            urlTemplate = relationshipURLTemplate;
        }

        TypeDefListResponse restResult = restClient.callTypeDefListGetRESTCall(methodName,
                                                                               urlTemplate,
                                                                               serverName,
                                                                               userId,
                                                                               getInheritedAttributes,
                                                                               getRelationshipAttributes);

        return restResult.getTypeDefList();
    }


    /**
     * Returns all the AttributeTypeDefs for an optional specific category.  If the category is null then
     * all attribute type defs are returned.
     *
     * @param userId   unique identifier for requesting user.
     * @param category enum value for the category of an AttributeTypeDef to return.
     *
     * @return AttributeTypeDefs list.
     *
     * @throws InvalidParameterException  the TypeDefCategory is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<OpenMetadataAttributeTypeDef> getAttributeTypeDefs(String                               userId,
                                                                   OpenMetadataAttributeTypeDefCategory category) throws InvalidParameterException,
                                                                                                                         PropertyServerException,
                                                                                                                         UserNotAuthorizedException
    {
        final String methodName  = "getAttributeTypeDefs";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/attribute-defs?category={2}";

        invalidParameterHandler.validateUserId(userId, methodName);

        AttributeTypeDefListResponse restResult;

        if (category == null)
        {
            restResult = restClient.callAttributeTypeDefListGetRESTCall(methodName,
                                                                        urlTemplate,
                                                                        serverName,
                                                                        userId,
                                                                        null);
        }
        else
        {
            restResult = restClient.callAttributeTypeDefListGetRESTCall(methodName,
                                                                        urlTemplate,
                                                                        serverName,
                                                                        userId,
                                                                        category.name());
        }

        return restResult.getAttributeTypeDefs();
    }


    /**
     * Return the types that are linked to the elements from the specified standard.
     *
     * @param userId       unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param standard     name of the standard null means any.
     * @param organization name of the organization null means any.
     * @param identifier   identifier of the element in the standard null means any.
     *
     * @return TypeDefs list  each entry in the list contains a TypeDef.  This is a structure
     * describing the TypeDef's category and properties.
     *
     * @throws InvalidParameterException  all attributes of the external id are null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public TypeDefList findTypesByExternalId(String  userId,
                                             boolean getInheritedAttributes,
                                             boolean getRelationshipAttributes,
                                             String  standard,
                                             String  organization,
                                             String  identifier) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName  = "findTypesByExternalId";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/external-id?getInheritedAttributes={2}&getRelationshipAttributes={3}&standard={4}&organization={5}&identifier={6}";

        invalidParameterHandler.validateUserId(userId, methodName);

        TypeDefListResponse restResult = restClient.callTypeDefListGetRESTCall(methodName,
                                                                               urlTemplate,
                                                                               serverName,
                                                                               userId,
                                                                               getInheritedAttributes,
                                                                               getRelationshipAttributes,
                                                                               standard,
                                                                               organization,
                                                                               identifier);

        return restResult.getTypeDefList();
    }


    /**
     * Returns all the TypeDefs for a specific subtype.  If a null result is returned it means the
     * type has no subtypes.     *
     * @param userId       unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param typeName     name of the standard null means any.
     *
     * @return TypeDefs list  each entry in the list contains a TypeDef.  This is a structure
     * describing the TypeDef's category and properties.  If null is returned as the TypeDef list it means the type
     * has no known subtypes
     *
     * @throws InvalidParameterException  all attributes of the external id are null.
     * @throws PropertyServerException    a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public TypeDefList getSubTypes(String  userId,
                                   boolean getInheritedAttributes,
                                   boolean getRelationshipAttributes,
                                   String  typeName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        final String methodName  = "getSubTypes";
        final String parameterName = "typeName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/sub-types?getInheritedAttributes={2}&getRelationshipAttributes={3}&typeName={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(typeName, parameterName, methodName);

        TypeDefListResponse restResult = restClient.callTypeDefListGetRESTCall(methodName,
                                                                               urlTemplate,
                                                                               serverName,
                                                                               userId,
                                                                               getInheritedAttributes,
                                                                               getRelationshipAttributes,
                                                                               typeName);


        return restResult.getTypeDefList();
    }


    /**
     * Return the TypeDef identified by the GUID.
     *
     * @param userId unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param guid   String unique id of the TypeDef
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the guid is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDef getTypeDefByGUID(String  userId,
                                                boolean getInheritedAttributes,
                                                boolean getRelationshipAttributes,
                                                String  guid) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName  = "getTypeDefByGUID";
        final String guidParameterName  = "guid";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/guid/{2}?getInheritedAttributes={3}&getRelationshipAttributes={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);

        TypeDefResponse restResult = restClient.callTypeDefGetRESTCall(methodName,
                                                                       urlTemplate,
                                                                       serverName,
                                                                       userId,
                                                                       guid,
                                                                       getInheritedAttributes,
                                                                       getRelationshipAttributes);


        return restResult.getTypeDef();
    }


    /**
     * Return the AttributeTypeDef identified by the GUID.
     *
     * @param userId unique identifier for requesting user.
     * @param guid   String unique id of the TypeDef
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the guid is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataAttributeTypeDef getAttributeTypeDefByGUID(String userId,
                                                                  String guid) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName  = "getAttributeTypeDefByGUID";
        final String guidParameterName  = "guid";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-attribute-types/guid/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);

        AttributeTypeDefResponse restResult = restClient.callAttributeTypeDefGetRESTCall(methodName,
                                                                                         urlTemplate,
                                                                                         serverName,
                                                                                         userId,
                                                                                         guid);


        return restResult.getAttributeTypeDef();
    }


    /**
     * Return the TypeDef identified by the unique name.
     *
     * @param userId unique identifier for requesting user.
     * @param getInheritedAttributes whether to include inherited attributes in the returned TypeDefs
     * @param getRelationshipAttributes whether to include relationship attributes in the returned TypeDefs
     * @param name   String name of the TypeDef.
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the name is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDef getTypeDefByName(String  userId,
                                                boolean getInheritedAttributes,
                                                boolean getRelationshipAttributes,
                                                String  name) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName  = "getTypeDefByName";
        final String nameParameterName  = "name";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/name/{2}?getInheritedAttributes={3}&getRelationshipAttributes={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(name, nameParameterName, methodName);

        TypeDefResponse restResult = restClient.callTypeDefGetRESTCall(methodName,
                                                                       urlTemplate,
                                                                       serverName,
                                                                       userId,
                                                                       name,
                                                                       getInheritedAttributes,
                                                                       getRelationshipAttributes);


        return restResult.getTypeDef();
    }


    /**
     * Return the AttributeTypeDef identified by the unique name.
     *
     * @param userId unique identifier for requesting user.
     * @param name   String name of the TypeDef.
     *
     * @return TypeDef structure describing its category and properties.
     *
     * @throws InvalidParameterException  the name is null.
     * @throws PropertyServerException    a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataAttributeTypeDef getAttributeTypeDefByName(String userId,
                                                                  String name) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName  = "getAttributeTypeDefByName";
        final String nameParameterName  = "name";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-attribute-types/name/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(name, nameParameterName, methodName);

        AttributeTypeDefResponse restResult = restClient.callAttributeTypeDefGetRESTCall(methodName,
                                                                                         urlTemplate,
                                                                                         serverName,
                                                                                         userId,
                                                                                         name);

        return restResult.getAttributeTypeDef();
    }


    /**
     * Add a new type definition for an entity, relationship or classification.  The type definition is homed in
     * the metadata access store's local repository: it is validated against the types already defined, stored
     * with the metadata so that it survives a restart, and announced to the other members of the cohort.
     * If no unique identifier is supplied, one is generated; if no version is supplied, it is version 1.
     *
     * @param userId unique identifier for requesting user.
     * @param newTypeDef the new type definition.
     * @return unique identifier of the new type definition
     * @throws InvalidParameterException the type definition is invalid, already defined, or conflicts with the
     *                                   types that are defined.
     * @throws PropertyServerException a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public String addTypeDef(String              userId,
                             OpenMetadataTypeDef newTypeDef) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        final String methodName             = "addTypeDef";
        final String typeDefParameterName   = "newTypeDef";
        final String nameParameterName      = "newTypeDef.name";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateObject(newTypeDef, typeDefParameterName, methodName);
        invalidParameterHandler.validateName(newTypeDef.getName(), nameParameterName, methodName);

        GUIDResponse restResult = restClient.callGUIDPostRESTCall(methodName,
                                                                  urlTemplate,
                                                                  newTypeDef,
                                                                  serverName,
                                                                  userId);

        return restResult.getGUID();
    }


    /**
     * Update a type definition that was added through the API.  The types from the open metadata archives, and
     * from other members of the cohort, are maintained by their originators and cannot be updated this way.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefPatch the changes to make and the version they apply to.
     * @return the updated type definition
     * @throws InvalidParameterException the type definition is not known, was not added through the API, is at a
     *                                   different version, or the patch is incompatible with it.
     * @throws PropertyServerException a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public OpenMetadataTypeDef updateTypeDef(String                   userId,
                                             OpenMetadataTypeDefPatch typeDefPatch) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName             = "updateTypeDef";
        final String patchParameterName     = "typeDefPatch";
        final String guidParameterName      = "typeDefPatch.typeDefGUID";
        final String nameParameterName      = "typeDefPatch.typeDefName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/update";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateObject(typeDefPatch, patchParameterName, methodName);
        invalidParameterHandler.validateGUID(typeDefPatch.getTypeDefGUID(), guidParameterName, methodName);
        invalidParameterHandler.validateName(typeDefPatch.getTypeDefName(), nameParameterName, methodName);

        TypeDefResponse restResult = restClient.callTypeDefPostRESTCall(methodName,
                                                                        urlTemplate,
                                                                        typeDefPatch,
                                                                        serverName,
                                                                        userId);

        return restResult.getTypeDef();
    }


    /**
     * Delete a type definition that was added through the API.  This is only possible while nothing uses it:
     * there must be no instances of the type, including soft-deleted ones, and no other type definition may
     * refer to it.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID unique identifier of the type definition.
     * @param typeDefName unique name of the type definition.
     * @throws InvalidParameterException the type definition is not known or was not added through the API.
     * @throws PropertyServerException a problem communicating with the metadata repository, or the type
     *                                 definition is still in use.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void deleteTypeDef(String userId,
                              String typeDefGUID,
                              String typeDefName) throws InvalidParameterException,
                                                         PropertyServerException,
                                                         UserNotAuthorizedException
    {
        final String methodName         = "deleteTypeDef";
        final String guidParameterName  = "typeDefGUID";
        final String nameParameterName  = "typeDefName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-types/guid/{2}/delete?typeDefName={3}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(typeDefGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(typeDefName, nameParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new NullRequestBody(),
                                        serverName,
                                        userId,
                                        typeDefGUID,
                                        typeDefName);
    }


    /**
     * Add a new enum definition, which can then be used as the type of attributes in new type definitions.
     * As with addTypeDef(), the enum definition is homed in the metadata access store's local repository.
     *
     * @param userId unique identifier for requesting user.
     * @param newEnumDef the new enum definition.
     * @return unique identifier of the new enum definition
     * @throws InvalidParameterException the enum definition is invalid or already defined.
     * @throws PropertyServerException a problem communicating with the metadata repository.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public String addEnumDef(String              userId,
                             OpenMetadataEnumDef newEnumDef) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        final String methodName             = "addEnumDef";
        final String enumDefParameterName   = "newEnumDef";
        final String nameParameterName      = "newEnumDef.name";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-attribute-types/enum-defs";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateObject(newEnumDef, enumDefParameterName, methodName);
        invalidParameterHandler.validateName(newEnumDef.getName(), nameParameterName, methodName);

        GUIDResponse restResult = restClient.callGUIDPostRESTCall(methodName,
                                                                  urlTemplate,
                                                                  newEnumDef,
                                                                  serverName,
                                                                  userId);

        return restResult.getGUID();
    }


    /**
     * Delete an enum definition that was added through the API.  This is only possible while no type definition
     * has an attribute of this type.
     *
     * @param userId unique identifier for requesting user.
     * @param enumDefGUID unique identifier of the enum definition.
     * @param enumDefName unique name of the enum definition.
     * @throws InvalidParameterException the enum definition is not known or was not added through the API.
     * @throws PropertyServerException a problem communicating with the metadata repository, or the enum
     *                                 definition is still in use.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void deleteEnumDef(String userId,
                              String enumDefGUID,
                              String enumDefName) throws InvalidParameterException,
                                                         PropertyServerException,
                                                         UserNotAuthorizedException
    {
        final String methodName         = "deleteEnumDef";
        final String guidParameterName  = "enumDefGUID";
        final String nameParameterName  = "enumDefName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/open-metadata-attribute-types/enum-defs/guid/{2}/delete?enumDefName={3}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(enumDefGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(enumDefName, nameParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new NullRequestBody(),
                                        serverName,
                                        userId,
                                        enumDefGUID,
                                        enumDefName);
    }


    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier for the metadata element
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public OpenMetadataElement getMetadataElementByGUID(String     userId,
                                                        String     elementGUID,
                                                        GetOptions getOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        final String methodName        = "getMetadataElementByGUID";
        final String guidParameterName = "elementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, guidParameterName, methodName);

        GetRequestBody requestBody = new GetRequestBody(getOptions);

        OpenMetadataElementResponse restResult = restClient.callOpenMetadataElementPostRESTCall(methodName,
                                                                                               urlTemplate,
                                                                                               requestBody,
                                                                                               serverName,
                                                                                               userId,
                                                                                               elementGUID);

        return restResult.getElement();
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     * <br><br>
     * The question is put to the server rather than answered here.  The server owns what an ambiguous unique
     * name means: it fails the request, because it cannot know which element the caller meant, and records
     * the elements it could not choose between as discovered duplicates so that a steward - or the automated
     * duplicate manager - has something to resolve.  Working the answer out on this side from a search would
     * produce the same failure while losing the record of it.
     *
     * @param userId caller's userId
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of the property to test - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties or null if not found
     *
     * @throws InvalidParameterException the unique name is null or not known.
     * @throws UserNotAuthorizedException the caller is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store, including more than one
     *                                 element having the name
     */
    @Override
    public OpenMetadataElement getMetadataElementByUniqueName(String     userId,
                                                              String     uniqueName,
                                                              String     uniquePropertyName,
                                                              GetOptions getOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String methodName        = "getMetadataElementByUniqueName";
        final String nameParameterName = "uniqueName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-unique-name";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(uniqueName, nameParameterName, methodName);

        UniqueNameRequestBody requestBody = new UniqueNameRequestBody(getOptions);

        requestBody.setName(uniqueName);
        requestBody.setNameParameterName(nameParameterName);
        requestBody.setNamePropertyName(uniquePropertyName == null ? OpenMetadataProperty.QUALIFIED_NAME.name : uniquePropertyName);

        OpenMetadataElementResponse restResult = restClient.callOpenMetadataElementPostRESTCall(methodName,
                                                                                                urlTemplate,
                                                                                                requestBody,
                                                                                                serverName,
                                                                                                userId);

        return restResult.getElement();
    }


    /**
     * Extract the type name from the options
     *
     * @param getOptions value from the external caller
     * @return type name to pass to the query
     */
    private String getQueryTypeName(GetOptions   getOptions)
    {
        String queryTypeName = null;

        if ((getOptions != null) && (getOptions.getMetadataElementTypeName() != null))
        {
            queryTypeName = getOptions.getMetadataElementTypeName();
        }

        return queryTypeName;
    }


    /**
     * Retrieve the metadata elements of the requested type that contain the requested string.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     *
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElementsWithString(String              userId,
                                                                    String              searchString,
                                                                    SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        final String methodName                = "findMetadataElementsWithString";
        final String searchStringParameterName = "searchString";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-search-string";

        invalidParameterHandler.validateUserId(userId, methodName);

        /*
         * Need either a type name or a query string to have a valid query
         */
        if ((searchOptions == null) ||
                ((searchOptions.getMetadataElementTypeName() == null) &&
                        ((searchOptions.getMetadataElementSubtypeNames() == null) || searchOptions.getMetadataElementSubtypeNames().isEmpty())))
        {
            invalidParameterHandler.validateSearchString(searchString, searchStringParameterName, methodName);
        }

        SearchStringRequestBody requestBody = new SearchStringRequestBody(searchOptions);

        requestBody.setSearchString(searchString);
        requestBody.setSearchStringParameterName(searchStringParameterName);

        OpenMetadataElementsResponse restResult = restClient.callOpenMetadataElementsPostRESTCall(methodName,
                                                                                                  urlTemplate,
                                                                                                  requestBody,
                                                                                                  serverName,
                                                                                                  userId);

        /*
         * The server reports how many elements it hid when it was asked to leave out content relevance classes.
         */
        if (restResult.getHiddenElementCounts() != null)
        {
            return new FilteredElementList<>(restResult.getElements(), restResult.getHiddenElementCounts());
        }

        return restResult.getElements();
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier, or description.
     * The breadth of the search is determined by the supplied anchorGUID.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param anchorGUID unique identifier of anchor
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public AnchorSearchMatches findElementsForAnchor(String        userId,
                                                     String        searchString,
                                                     String        anchorGUID,
                                                     SearchOptions searchOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        final String methodName                = "findElementsForAnchor";
        final String contextParameterName      = "anchorGUID";
        final String searchStringParameterName = "searchString";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-search-string/for-anchor/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(anchorGUID, contextParameterName, methodName);

        if ((searchOptions == null) ||
                ((searchOptions.getMetadataElementTypeName() == null) &&
                        ((searchOptions.getMetadataElementSubtypeNames() == null) || searchOptions.getMetadataElementSubtypeNames().isEmpty())))
        {
            invalidParameterHandler.validateSearchString(searchString, searchStringParameterName, methodName);
        }

        SearchStringRequestBody requestBody = new SearchStringRequestBody(searchOptions);

        requestBody.setSearchString(searchString);
        requestBody.setSearchStringParameterName(searchStringParameterName);

        AnchorSearchMatchesResponse restResult = restClient.callAnchorSearchMatchesPostRESTCall(methodName,
                                                                                                  urlTemplate,
                                                                                                  requestBody,
                                                                                                  serverName,
                                                                                                  userId,
                                                                                                  anchorGUID);

        return restResult.getElement();
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier or description.
     * The breadth of the search is determined by the supplied domain name. The results are organized by anchor element.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by anchor.
     * A page may therefore hold fewer anchors than pageSize, and an anchor whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param anchorDomainName name of open metadata type for the domain
     * @param searchOptions multiple options to control the query

     *
     * @return list of matching metadata elements (or null if no elements match the name)
     *
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<AnchorSearchMatches> findElementsInAnchorDomain(String        userId,
                                                                String        searchString,
                                                                String        anchorDomainName,
                                                                SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        final String methodName                = "findElementsInAnchorDomain";
        final String contextParameterName      = "anchorDomainName";
        final String searchStringParameterName = "searchString";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-search-string/in-anchor-domain/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(anchorDomainName, contextParameterName, methodName);

        if ((searchOptions == null) ||
                ((searchOptions.getMetadataElementTypeName() == null) &&
                        ((searchOptions.getMetadataElementSubtypeNames() == null) || searchOptions.getMetadataElementSubtypeNames().isEmpty())))
        {
            invalidParameterHandler.validateSearchString(searchString, searchStringParameterName, methodName);
        }

        SearchStringRequestBody requestBody = new SearchStringRequestBody(searchOptions);

        requestBody.setSearchString(searchString);
        requestBody.setSearchStringParameterName(searchStringParameterName);

        AnchorSearchMatchesListResponse restResult = restClient.callAnchorSearchMatchesListPostRESTCall(methodName,
                                                                                                        urlTemplate,
                                                                                                        requestBody,
                                                                                                        serverName,
                                                                                                        userId,
                                                                                                        anchorDomainName);

        /*
         * The server reports how many elements it hid when it was asked to leave out content relevance classes.
         */
        if (restResult.getHiddenElementCounts() != null)
        {
            return new FilteredElementList<>(restResult.getElements(), restResult.getHiddenElementCounts());
        }

        return restResult.getElements();
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier, or description.
     * The breadth of the search is determined by the supplied scope guid. The results are organized by anchor element.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by anchor.
     * A page may therefore hold fewer anchors than pageSize, and an anchor whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param userId caller's userId
     * @param searchString name to retrieve
     * @param anchorScopeGUID unique identifier of the scope to use
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     *
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<AnchorSearchMatches> findElementsInAnchorScope(String        userId,
                                                               String        searchString,
                                                               String        anchorScopeGUID,
                                                               SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        final String methodName                = "findElementsInAnchorScope";
        final String contextParameterName      = "anchorScopeGUID";
        final String searchStringParameterName = "searchString";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-search-string/in-anchor-scope/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(anchorScopeGUID, contextParameterName, methodName);

        if ((searchOptions == null) ||
                ((searchOptions.getMetadataElementTypeName() == null) &&
                        ((searchOptions.getMetadataElementSubtypeNames() == null) || searchOptions.getMetadataElementSubtypeNames().isEmpty())))
        {
            invalidParameterHandler.validateSearchString(searchString, searchStringParameterName, methodName);
        }

        SearchStringRequestBody requestBody = new SearchStringRequestBody(searchOptions);

        requestBody.setSearchString(searchString);
        requestBody.setSearchStringParameterName(searchStringParameterName);

        AnchorSearchMatchesListResponse restResult = restClient.callAnchorSearchMatchesListPostRESTCall(methodName,
                                                                                                        urlTemplate,
                                                                                                        requestBody,
                                                                                                        serverName,
                                                                                                        userId,
                                                                                                        anchorScopeGUID);

        /*
         * The server reports how many elements it hid when it was asked to leave out content relevance classes.
         */
        if (restResult.getHiddenElementCounts() != null)
        {
            return new FilteredElementList<>(restResult.getElements(), restResult.getHiddenElementCounts());
        }

        return restResult.getElements();
    }


    /**
     * Retrieve the metadata elements connected to the supplied element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier for the starting metadata element
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public   RelatedMetadataElementList getRelatedMetadataElements(String       userId,
                                                                   String       elementGUID,
                                                                   int          startingAtEnd,
                                                                   String       relationshipTypeName,
                                                                   QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        final String methodName            = "getRelatedMetadataElements";
        final String guidParameterName     = "elementGUID";

        final String allURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/any-type?startingAtEnd={3}";
        final String specificURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/type/{3}?startingAtEnd={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, guidParameterName, methodName);

        RelatedMetadataElementListResponse restResult;

        ResultsRequestBody requestBody = new ResultsRequestBody(queryOptions);

        if (relationshipTypeName == null)
        {
            restResult = restClient.callRelatedMetadataElementListPostRESTCall(methodName,
                                                                               allURLTemplate,
                                                                               requestBody,
                                                                               serverName,
                                                                               userId,
                                                                               elementGUID,
                                                                               startingAtEnd);
        }
        else
        {
            restResult = restClient.callRelatedMetadataElementListPostRESTCall(methodName,
                                                                               specificURLTemplate,
                                                                               requestBody,
                                                                               serverName,
                                                                               userId,
                                                                               elementGUID,
                                                                               relationshipTypeName,
                                                                               startingAtEnd);
        }

        return restResult.getRelatedElementList();
    }


    /**
     * Return all the elements that are anchored to an asset plus relationships between these elements and to other elements.
     *
     * @param userId name of the server instances for this request
     * @param elementGUID  unique identifier for the element
     * @param queryOptions multiple options to control the query
     *
     * @return graph of elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public OpenMetadataElementGraph getAnchoredElementsGraph(String       userId,
                                                             String       elementGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        final String methodName        = "getAnchoredElementsGraph";
        final String guidParameterName = "elementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/with-anchored-elements";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, guidParameterName, methodName);

        ResultsRequestBody requestBody = new ResultsRequestBody(queryOptions);

        OpenMetadataGraphResponse restResult = restClient.callOpenMetadataGraphPostRESTCall(methodName,
                                                                                            urlTemplate,
                                                                                            requestBody,
                                                                                            serverName,
                                                                                            userId,
                                                                                            elementGUID);

        return restResult.getElement();
    }


    /**
     * Retrieve the metadata element connected to the supplied element for a relationship type that only allows one
     * relationship to be attached.
     *
     * @param userId                 caller's userId
     * @param elementGUID            unique identifier for the starting metadata element
     * @param startingAtEnd          indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName   type name of relationships to follow (or null for all)
     * @param getOptions multiple options to control the query
     *
     * @return related element
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store or multiple relationships have been returned
     */
    @Override
    public RelatedMetadataElement getRelatedMetadataElement(String     userId,
                                                            String     elementGUID,
                                                            int        startingAtEnd,
                                                            String     relationshipTypeName,
                                                            GetOptions getOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        final String methodName = "getRelatedMetadataElement";

        QueryOptions queryOptions = new QueryOptions(getOptions);
        RelatedMetadataElementList  relationships = this.getRelatedMetadataElements(userId,
                                                                                     elementGUID,
                                                                                     startingAtEnd,
                                                                                     relationshipTypeName,
                                                                                     queryOptions);

        if ((relationships != null) && (relationships.getElementList() != null) && (!relationships.getElementList().isEmpty()))
        {
            if (relationships.getElementList().size() == 1)
            {
                return relationships.getElementList().get(0);
            }
            else
            {
                RelatedMetadataElement result = null;

                for (RelatedMetadataElement relatedMetadataElement : relationships.getElementList())
                {
                    if (relatedMetadataElement != null)
                    {
                        if (result == null)
                        {
                            result = relatedMetadataElement;
                        }
                        else
                        {
                            /*
                             * Multiple relationships have been returned
                             */
                            throw new PropertyServerException(OMFServicesErrorCode.MULTIPLE_RELATIONSHIPS_FOUND.getMessageDefinition(relationshipTypeName, elementGUID),
                                                              this.getClass().getName(),
                                                              methodName);
                        }
                    }
                }

                return result;
            }
        }

        return null;
    }


    /**
     * Return each of the versions of a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID            unique identifier for the metadata element
     * @param queryOptions multiple options to control the query
     *
     * @return a list of classifications matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public  List<OpenMetadataElement> getMetadataElementHistory(String                 userId,
                                                                String                 elementGUID,
                                                                HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                            UserNotAuthorizedException,
                                                                                                            PropertyServerException
    {
        final String methodName = "getMetadataElementHistory";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/history";

        invalidParameterHandler.validateUserId(userId, methodName);

        HistoryRequestBody requestBody = new HistoryRequestBody(queryOptions);

        OpenMetadataElementsResponse restResult = restClient.callOpenMetadataElementsPostRESTCall(methodName,
                                                                                                  urlTemplate,
                                                                                                  requestBody,
                                                                                                  serverName,
                                                                                                  userId,
                                                                                                  elementGUID);

        return restResult.getElements();
    }



    /**
     * Return each of the versions of a metadata element's classification.
     *
     * @param userId caller's userId
     * @param elementGUID            unique identifier for the metadata element
     * @param classificationName name of the classification to retrieve
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public  List<AttachedClassification> getClassificationHistory(String                 userId,
                                                                  String                 elementGUID,
                                                                  String                 classificationName,
                                                                  HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                              UserNotAuthorizedException,
                                                                                                              PropertyServerException
    {
        final String methodName = "getClassificationHistory";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/classifications/{3}/history";

        invalidParameterHandler.validateUserId(userId, methodName);

        HistoryRequestBody requestBody = new HistoryRequestBody(queryOptions);

        AttachedClassificationsResponse restResult = restClient.callAttachedClassificationsPostRESTCall(methodName,
                                                                                                        urlTemplate,
                                                                                                        requestBody,
                                                                                                        serverName,
                                                                                                        userId,
                                                                                                        elementGUID,
                                                                                                        classificationName);

        return restResult.getClassifications();
    }


    /**
     * Retrieve the relationships linking to the supplied elements.
     *
     * @param userId caller's userId
     * @param metadataElementAtEnd1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElementAtEnd2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public   OpenMetadataRelationshipList getMetadataElementRelationships(String              userId,
                                                                          String              metadataElementAtEnd1GUID,
                                                                          String              metadataElementAtEnd2GUID,
                                                                          String              relationshipTypeName,
                                                                          QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                   UserNotAuthorizedException,
                                                                                                                   PropertyServerException
    {
        final String methodName            = "getRelatedMetadataElements";
        final String guid1ParameterName    = "metadataElementAtEnd1GUID";

        final String allURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/linked-by-any-type/to-elements/{3}";
        final String specificURLTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/linked-by-type/{3}/to-elements/{4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementAtEnd1GUID, guid1ParameterName, methodName);

        ResultsRequestBody requestBody = new ResultsRequestBody(queryOptions);

        OpenMetadataRelationshipListResponse restResult;

        if (relationshipTypeName == null)
        {
            restResult = restClient.callOpenMetadataRelationshipListPostRESTCall(methodName,
                                                                                 allURLTemplate,
                                                                                 requestBody,
                                                                                 serverName,
                                                                                 userId,
                                                                                 metadataElementAtEnd1GUID,
                                                                                 metadataElementAtEnd2GUID);
        }
        else
        {
            restResult = restClient.callOpenMetadataRelationshipListPostRESTCall(methodName,
                                                                                 specificURLTemplate,
                                                                                 requestBody,
                                                                                 serverName,
                                                                                 userId,
                                                                                 metadataElementAtEnd1GUID,
                                                                                 relationshipTypeName,
                                                                                 metadataElementAtEnd2GUID);
        }

        return restResult.getRelationshipList();
    }


    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId caller's userId
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<OpenMetadataElement> findMetadataElements(String                userId,
                                                          SearchProperties      searchProperties,
                                                          SearchClassifications matchClassifications,
                                                          QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        final String methodName = "findMetadataElements";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-search-conditions";

        invalidParameterHandler.validateUserId(userId, methodName);

        FindRequestBody requestBody = new FindRequestBody(queryOptions);

        requestBody.setSearchProperties(searchProperties);
        requestBody.setMatchClassifications(matchClassifications);

        OpenMetadataElementsResponse restResult = restClient.callOpenMetadataElementsPostRESTCall(methodName,
                                                                                                  urlTemplate,
                                                                                                  requestBody,
                                                                                                  serverName,
                                                                                                  userId);

        /*
         * The server reports how many elements it hid when it was asked to leave out content relevance classes.
         */
        if (restResult.getHiddenElementCounts() != null)
        {
            return new FilteredElementList<>(restResult.getElements(), restResult.getHiddenElementCounts());
        }

        return restResult.getElements();
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements(), but returns the number of matching elements rather than the elements
     * themselves.
     *
     * @param userId caller's userId
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of elements matching the supplied criteria.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public long countMetadataElements(String                userId,
                                     SearchProperties      searchProperties,
                                     SearchClassifications matchClassifications,
                                     QueryOptions          queryOptions,
                                     boolean               pushDown) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String methodName = "countMetadataElements";

        /*
         * pushDown is a query parameter rather than a field of the request body, so it is written into the URL
         * here.  It is a boolean, so there is nothing to escape.
         */
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/by-search-conditions/count?pushDown=" + pushDown;

        invalidParameterHandler.validateUserId(userId, methodName);

        FindRequestBody requestBody = new FindRequestBody(queryOptions);

        requestBody.setSearchProperties(searchProperties);
        requestBody.setMatchClassifications(matchClassifications);

        CountResponse restResult = restClient.callCountPostRESTCall(methodName,
                                                                    urlTemplate,
                                                                    requestBody,
                                                                    serverName,
                                                                    userId);

        return restResult.getCount();
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of pages.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes of
     *                           the named type match too.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes of
     *                           the named type match too.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of relationships.  Null means no matching relationships.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationshipList findRelationshipsBetweenMetadataElements(String           userId,
                                                                                 String           relationshipTypeName,
                                                                                 List<String>     relationshipSubtypeNames,
                                                                                 List<String>     end1EntityGUIDs,
                                                                                 String           end1EntityTypeName,
                                                                                 List<String>     end2EntityGUIDs,
                                                                                 String           end2EntityTypeName,
                                                                                 EndMatchCriteria endMatchCriteria,
                                                                                 SearchProperties searchProperties,
                                                                                 QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException
    {
        final String methodName = "findRelationshipsBetweenMetadataElements";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/relationships/by-search-conditions";

        invalidParameterHandler.validateUserId(userId, methodName);

        FindRelationshipRequestBody requestBody = new FindRelationshipRequestBody(queryOptions);

        requestBody.setRelationshipTypeName(relationshipTypeName);
        requestBody.setRelationshipSubtypeNames(relationshipSubtypeNames);
        requestBody.setSearchProperties(searchProperties);
        requestBody.setEnd1EntityGUIDs(end1EntityGUIDs);
        requestBody.setEnd1EntityTypeName(end1EntityTypeName);
        requestBody.setEnd2EntityGUIDs(end2EntityGUIDs);
        requestBody.setEnd2EntityTypeName(end2EntityTypeName);
        requestBody.setEndMatchCriteria(endMatchCriteria);

        OpenMetadataRelationshipListResponse restResult = restClient.callOpenMetadataRelationshipListPostRESTCall(methodName,
                                                                                                                  urlTemplate,
                                                                                                                  requestBody,
                                                                                                                  serverName,
                                                                                                                  userId);

        return restResult.getRelationshipList();
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search
     * semantics as findRelationshipsBetweenMetadataElements(), but returns the number of matching relationships
     * rather than the relationships themselves.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes of
     *                           the named type match too.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes of
     *                           the named type match too.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of relationships matching the supplied criteria.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public long countRelationshipsBetweenMetadataElements(String           userId,
                                                          String           relationshipTypeName,
                                                          List<String>     relationshipSubtypeNames,
                                                          List<String>     end1EntityGUIDs,
                                                          String           end1EntityTypeName,
                                                          List<String>     end2EntityGUIDs,
                                                          String           end2EntityTypeName,
                                                          EndMatchCriteria endMatchCriteria,
                                                          SearchProperties searchProperties,
                                                          QueryOptions     queryOptions,
                                                          boolean          pushDown) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String methodName = "countRelationshipsBetweenMetadataElements";

        /*
         * pushDown is a query parameter rather than a field of the request body, so it is written into the URL
         * here.  It is a boolean, so there is nothing to escape.
         */
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/relationships/by-search-conditions/count?pushDown=" + pushDown;

        invalidParameterHandler.validateUserId(userId, methodName);

        FindRelationshipRequestBody requestBody = new FindRelationshipRequestBody(queryOptions);

        requestBody.setRelationshipTypeName(relationshipTypeName);
        requestBody.setRelationshipSubtypeNames(relationshipSubtypeNames);
        requestBody.setSearchProperties(searchProperties);
        requestBody.setEnd1EntityGUIDs(end1EntityGUIDs);
        requestBody.setEnd1EntityTypeName(end1EntityTypeName);
        requestBody.setEnd2EntityGUIDs(end2EntityGUIDs);
        requestBody.setEnd2EntityTypeName(end2EntityTypeName);
        requestBody.setEndMatchCriteria(endMatchCriteria);

        CountResponse restResult = restClient.callCountPostRESTCall(methodName,
                                                                    urlTemplate,
                                                                    requestBody,
                                                                    serverName,
                                                                    userId);

        return restResult.getCount();
    }


    /**
     * Retrieve the relationship using its unique identifier.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier for the relationship
     * @param getOptions multiple options to control the query
     *
     * @return relationship properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public OpenMetadataRelationship getRelationshipByGUID(String     userId,
                                                          String     relationshipGUID,
                                                          GetOptions getOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String methodName = "getRelationshipByGUID";
        final String guidParameterName = "relationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/relationships/by-guid/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        GetRequestBody requestBody = new GetRequestBody(getOptions);

        OpenMetadataRelationshipResponse restResult = restClient.callOpenMetadataRelationshipPostRESTCall(methodName,
                                                                                                          urlTemplate,
                                                                                                          requestBody,
                                                                                                          serverName,
                                                                                                          userId,
                                                                                                          relationshipGUID);

        return restResult.getElement();
    }


    /**
     * Return each of the versions of a relationship.
     *
     * @param userId caller's userId
     * @param relationshipGUID            unique identifier for the relationship
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    @Override
    public  OpenMetadataRelationshipList getRelationshipHistory(String                 userId,
                                                                String                 relationshipGUID,
                                                                HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        final String methodName = "getRelationshipHistory";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/relationships/{2}/history";

        invalidParameterHandler.validateUserId(userId, methodName);

        HistoryRequestBody requestBody = new HistoryRequestBody(queryOptions);

        OpenMetadataRelationshipListResponse restResult = restClient.callOpenMetadataRelationshipListPostRESTCall(methodName,
                                                                                                                  urlTemplate,
                                                                                                                  requestBody,
                                                                                                                  serverName,
                                                                                                                  userId,
                                                                                                                  relationshipGUID);

        return restResult.getRelationshipList();
    }



    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName typeName for the new element
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties of the new metadata element
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public String createMetadataElementInStore(String                            userId,
                                               String                             metadataElementTypeName,
                                               NewElementOptions                 newElementOptions,
                                               Map<String, NewElementProperties> initialClassifications,
                                               NewElementProperties              properties,
                                               NewElementProperties              parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        final String methodName               = "createMetadataElementInStore";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements";

        invalidParameterHandler.validateUserId(userId, methodName);

        if ((newElementOptions != null) && (newElementOptions.getParentGUID() != null))
        {
            final String parentRelationshipTypeNameParameterName = "parentRelationshipTypeName";

            invalidParameterHandler.validateName(newElementOptions.getParentRelationshipTypeName(), parentRelationshipTypeNameParameterName, methodName);
        }

        NewOpenMetadataElementRequestBody requestBody = new NewOpenMetadataElementRequestBody(newElementOptions);

        requestBody.setTypeName(metadataElementTypeName);
        requestBody.setInitialClassifications(initialClassifications);
        requestBody.setProperties(properties);
        requestBody.setParentRelationshipProperties(parentRelationshipProperties);

        GUIDResponse restResult = restClient.callGUIDPostRESTCall(methodName,
                                                                  urlTemplate,
                                                                  requestBody,
                                                                  serverName,
                                                                  userId);

        return restResult.getGUID();
    }


    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName expected type name for the new element
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public String createMetadataElementFromTemplate(String                            userId,
                                                    String                            metadataElementTypeName,
                                                    TemplateOptions                   templateOptions,
                                                    String                            templateGUID,
                                                    ElementProperties                 replacementProperties,
                                                    Map<String, NewElementProperties> replacementClassifications,
                                                    Map<String, String>               placeholderProperties,
                                                    NewElementProperties              parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        final String methodName                = "createMetadataElementFromTemplate";
        final String templateGUIDParameterName = "templateGUID";

        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/from-template";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(templateGUID, templateGUIDParameterName, methodName);

        if ((templateOptions != null) && (templateOptions.getParentGUID() != null))
        {
            final String parentRelationshipTypeNameParameterName = "parentRelationshipTypeName";

            invalidParameterHandler.validateName(templateOptions.getParentRelationshipTypeName(), parentRelationshipTypeNameParameterName, methodName);
        }

        OpenMetadataTemplateRequestBody requestBody = new OpenMetadataTemplateRequestBody(templateOptions);

        requestBody.setTypeName(metadataElementTypeName);
        requestBody.setTemplateGUID(templateGUID);
        requestBody.setReplacementProperties(replacementProperties);
        requestBody.setReplacementClassifications(replacementClassifications);
        requestBody.setPlaceholderPropertyValues(placeholderProperties);
        requestBody.setParentRelationshipProperties(parentRelationshipProperties);

        GUIDResponse restResult = restClient.callGUIDPostRESTCall(methodName,
                                                                  urlTemplate,
                                                                  requestBody,
                                                                  serverName,
                                                                  userId);

        return restResult.getGUID();
    }


    /**
     * Update the properties of a specific metadata element.  The properties must match the type definition associated with the
     * metadata element when it was created.  However, it is possible to update a few properties, or replace all them by
     * the value used in the replaceProperties flag.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties             new properties for the metadata element
     *
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  either the unique identifier or the properties are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public boolean updateMetadataElementInStore(String            userId,
                                                String            metadataElementGUID,
                                                UpdateOptions     updateOptions,
                                                ElementProperties properties) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String methodName        = "updateMetadataElementInStore";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/update-properties";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        UpdatePropertiesRequestBody requestBody = new UpdatePropertiesRequestBody(updateOptions);

        requestBody.setProperties(properties);

        BooleanResponse response = restClient.callBooleanPostRESTCall(methodName,
                                                                      urlTemplate,
                                                                      requestBody,
                                                                      serverName,
                                                                      userId,
                                                                      metadataElementGUID);

        return response.getFlag();
    }


    /**
     * Change the unique identifier of a metadata element.  This is used if two different elements are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the element.
     *
     * @param userId                  caller's userId
     * @param metadataElementGUID     current unique identifier of the metadata element
     * @param metadataSourceOptions   options to control access to open metadata
     * @param newMetadataElementGUID  new unique identifier for the metadata element
     *
     * @throws InvalidParameterException  either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reIdentifyMetadataElementInStore(String                userId,
                                                 String                metadataElementGUID,
                                                 MetadataSourceOptions metadataSourceOptions,
                                                 String                newMetadataElementGUID) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        final String methodName           = "reIdentifyMetadataElementInStore";
        final String guidParameterName    = "metadataElementGUID";
        final String newGUIDParameterName = "newMetadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/re-identify";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateGUID(newMetadataElementGUID, newGUIDParameterName, methodName);

        ReIdentifyRequestBody requestBody = new ReIdentifyRequestBody(metadataSourceOptions);

        requestBody.setNewGUID(newMetadataElementGUID);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Change the type of a metadata element.  Typically, this action is taken to move an element's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newTypeName            name of the new type for the metadata element
     *
     * @throws InvalidParameterException  the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reTypeMetadataElementInStore(String                userId,
                                             String                metadataElementGUID,
                                             MetadataSourceOptions metadataSourceOptions,
                                             String                newTypeName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String methodName               = "reTypeMetadataElementInStore";
        final String guidParameterName        = "metadataElementGUID";
        final String newTypeNameParameterName = "newTypeName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/re-type";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(newTypeName, newTypeNameParameterName, methodName);

        ReTypeRequestBody requestBody = new ReTypeRequestBody(metadataSourceOptions);

        requestBody.setNewTypeName(newTypeName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Change the home repository of a metadata element.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this element moves to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param userId                        caller's userId
     * @param metadataElementGUID           unique identifier of the metadata element to update
     * @param metadataSourceOptions         options to control access to open metadata
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     *
     * @throws InvalidParameterException  the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reHomeMetadataElementInStore(String                userId,
                                             String                metadataElementGUID,
                                             MetadataSourceOptions metadataSourceOptions,
                                             String                newHomeMetadataCollectionId,
                                             String                newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        final String methodName            = "reHomeMetadataElementInStore";
        final String guidParameterName     = "metadataElementGUID";
        final String newHomeParameterName  = "newHomeMetadataCollectionId";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/re-home";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateGUID(newHomeMetadataCollectionId, newHomeParameterName, methodName);

        ReHomeRequestBody requestBody = new ReHomeRequestBody(metadataSourceOptions);

        requestBody.setNewHomeMetadataCollectionId(newHomeMetadataCollectionId);
        requestBody.setNewHomeMetadataCollectionName(newHomeMetadataCollectionName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Change the unique identifier of a relationship.  This is used if two different relationships are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the relationship.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       current unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newRelationshipGUID    new unique identifier for the relationship
     *
     * @throws InvalidParameterException  either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reIdentifyRelationshipInStore(String                userId,
                                              String                relationshipGUID,
                                              MetadataSourceOptions metadataSourceOptions,
                                              String                newRelationshipGUID) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        final String methodName           = "reIdentifyRelationshipInStore";
        final String guidParameterName    = "relationshipGUID";
        final String newGUIDParameterName = "newRelationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/re-identify";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);
        invalidParameterHandler.validateGUID(newRelationshipGUID, newGUIDParameterName, methodName);

        ReIdentifyRequestBody requestBody = new ReIdentifyRequestBody(metadataSourceOptions);

        requestBody.setNewGUID(newRelationshipGUID);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Change the type of a relationship.  Typically, this action is taken to move a relationship's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the relationship.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       unique identifier of the relationship to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newTypeName            name of the new type for the relationship
     *
     * @throws InvalidParameterException  the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reTypeRelationshipInStore(String                userId,
                                          String                relationshipGUID,
                                          MetadataSourceOptions metadataSourceOptions,
                                          String                newTypeName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        final String methodName               = "reTypeRelationshipInStore";
        final String guidParameterName        = "relationshipGUID";
        final String newTypeNameParameterName = "newTypeName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/re-type";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(newTypeName, newTypeNameParameterName, methodName);

        ReTypeRequestBody requestBody = new ReTypeRequestBody(metadataSourceOptions);

        requestBody.setNewTypeName(newTypeName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Change the home repository of a relationship.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this relationship moves to
     * working from a different repository in the open metadata repository cohort.
     *
     * @param userId                        caller's userId
     * @param relationshipGUID              unique identifier of the relationship to update
     * @param metadataSourceOptions         options to control access to open metadata
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     *
     * @throws InvalidParameterException  the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reHomeRelationshipInStore(String                userId,
                                          String                relationshipGUID,
                                          MetadataSourceOptions metadataSourceOptions,
                                          String                newHomeMetadataCollectionId,
                                          String                newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        final String methodName           = "reHomeRelationshipInStore";
        final String guidParameterName    = "relationshipGUID";
        final String newHomeParameterName = "newHomeMetadataCollectionId";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/re-home";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);
        invalidParameterHandler.validateGUID(newHomeMetadataCollectionId, newHomeParameterName, methodName);

        ReHomeRequestBody requestBody = new ReHomeRequestBody(metadataSourceOptions);

        requestBody.setNewHomeMetadataCollectionId(newHomeMetadataCollectionId);
        requestBody.setNewHomeMetadataCollectionName(newHomeMetadataCollectionName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }



    /**
     * Update the zone membership to increase its visibility.  The publishZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define publishZones.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void publishMetadataElement(String                userId,
                                       String                metadataElementGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        final String methodName        = "publishMetadataElement";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/publish";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new MetadataSourceRequestBody(metadataSourceOptions),
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Update the zone membership to reduce its visibility.  The defaultZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define defaultZones.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void withdrawMetadataElement(String                userId,
                                        String                metadataElementGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String methodName        = "withdrawMetadataElement";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/withdraw";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new MetadataSourceRequestBody(metadataSourceOptions),
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Undo the last update to a metadata element, restoring its previous version.  Undo works on the one element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the element has no previous version
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void undoMetadataElementUpdate(String                userId,
                                          String                metadataElementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        final String methodName        = "undoMetadataElementUpdate";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/undo";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new MetadataSourceRequestBody(metadataSourceOptions),
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Reverse the delete or archive that removed a metadata element.  Everything the same delete or archive changed -
     * the members a cascaded delete removed, the elements an archive classified - is restored with it.  A purged element
     * can not be restored.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the element is neither deleted nor archived
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void restoreMetadataElementInStore(String                userId,
                                              String                metadataElementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String methodName        = "restoreMetadataElementInStore";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/restore";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new MetadataSourceRequestBody(metadataSourceOptions),
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Check, and correct, the governance zones and anchor ownership held in Anchors classifications.  These record the zones that
     * govern each element - its own if it has a ZoneMembership classification, otherwise its anchor's - and are
     * used to filter searches by the zones the caller can read.  They can be out of date in a repository populated
     * before the server maintained them, or for elements loaded from an open metadata archive.  With a unique
     * identifier, the element is checked, and if it is an anchor, so are its members.  With null, every element in
     * the repository is checked.  Each correction is sent to the repository that owns the classification, as
     * recorded in its header: its home metadata collection, or for metadata from an external source, the cohort
     * member that replicates it.  Reference copies are therefore corrected through the cohort member that owns
     * them, which then sends the change to the other members.  An element that can not be checked or corrected,
     * for example because that member is not connected, is logged by the server and the check moves on; once
     * every element has been checked, the request fails with PropertyServerException if there were any.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the element to check, or null for the whole repository
     * @param metadataSourceOptions  options to control access to open metadata
     * @return number of Anchors classifications that were corrected
     *
     * @throws InvalidParameterException  the element is not known or not visible to the caller
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store, or some elements could not be corrected
     */
    @Override
    public long resynchronizeAnchorsZoneMembership(String                userId,
                                                   String                metadataElementGUID,
                                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        final String methodName  = "resynchronizeAnchorsZoneMembership";
        final String urlRoot     = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements";

        invalidParameterHandler.validateUserId(userId, methodName);

        CountResponse restResult;

        if (metadataElementGUID == null)
        {
            restResult = restClient.callCountPostRESTCall(methodName,
                                                          urlRoot + "/anchors-zone-membership/resynchronize",
                                                          new MetadataSourceRequestBody(metadataSourceOptions),
                                                          serverName,
                                                          userId);
        }
        else
        {
            restResult = restClient.callCountPostRESTCall(methodName,
                                                          urlRoot + "/{2}/anchors-zone-membership/resynchronize",
                                                          new MetadataSourceRequestBody(metadataSourceOptions),
                                                          serverName,
                                                          userId,
                                                          metadataElementGUID);
        }

        return restResult.getCount();
    }


    /**
     * Undo the last update to a relationship, restoring its previous properties.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the relationship has no previous version
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void undoRelationshipUpdate(String                userId,
                                       String                relationshipGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        final String methodName        = "undoRelationshipUpdate";
        final String guidParameterName = "relationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/undo";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new MetadataSourceRequestBody(metadataSourceOptions),
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Restore a soft-deleted relationship.  Both its ends must be active.
     *
     * @param userId                 caller's userId
     * @param relationshipGUID       unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the relationship is not deleted, or one of its ends is not active
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void restoreRelationshipInStore(String                userId,
                                           String                relationshipGUID,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        final String methodName        = "restoreRelationshipInStore";
        final String guidParameterName = "relationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/restore";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new MetadataSourceRequestBody(metadataSourceOptions),
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Update the status of specific metadata element. The new status must match a status value that is defined for the element's type
     * assigned when it was created.  The effectivity dates control the visibility of the element
     * through specific APIs.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom          the date when this element is active - null for active now
     * @param effectiveTo            the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void updateMetadataElementEffectivityInStore(String                userId,
                                                        String                metadataElementGUID,
                                                        MetadataSourceOptions metadataSourceOptions,
                                                        Date                  effectiveFrom,
                                                        Date                  effectiveTo) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String methodName        = "updateMetadataElementEffectivityInStore";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/update-effectivity";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        UpdateEffectivityDatesRequestBody requestBody = new UpdateEffectivityDatesRequestBody(metadataSourceOptions);

        requestBody.setEffectiveFrom(effectiveFrom);
        requestBody.setEffectiveTo(effectiveTo);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Delete a specific metadata element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param deleteOptions options for a delete request
     *
     * @throws InvalidParameterException  the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void deleteMetadataElementInStore(String        userId,
                                             String        metadataElementGUID,
                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        final String methodName        = "deleteMetadataElementInStore";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/delete";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        OpenMetadataDeleteRequestBody requestBody = new OpenMetadataDeleteRequestBody(deleteOptions);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Archive a specific metadata element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param deleteOptions description of the archiving process
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void archiveMetadataElementInStore(String                userId,
                                              String                metadataElementGUID,
                                              DeleteOptions         deleteOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        final String methodName        = "archiveMetadataElementInStore";
        final String guidParameterName = "metadataElementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/archive";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        DeleteElementRequestBody requestBody = new DeleteElementRequestBody(deleteOptions);

        requestBody.setDeleteMethod(DeleteMethod.ARCHIVE); // Just in case the caller is being funny

        if (requestBody.getArchiveProcess() == null)
        {
            requestBody.setArchiveProcess(serverName);
        }

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID);
    }


    /**
     * Add a new classification to the metadata element.  Note that only one classification with the same name can be attached to
     * a metadata element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param classificationName     name of the classification to add (if the classification is already present then use reclassify)
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties             properties to store in the new classification.  These must conform to the valid properties associated with the
     *                               classification name
     *
     * @throws InvalidParameterException  the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                    valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void classifyMetadataElementInStore(String                userId,
                                               String                metadataElementGUID,
                                               String                classificationName,
                                               MetadataSourceOptions metadataSourceOptions,
                                               NewElementProperties  properties) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String methodName                  = "classifyMetadataElementInStore";
        final String guidParameterName           = "metadataElementGUID";
        final String classificationParameterName = "classificationName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/classifications/{3}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        NewOpenMetadataClassificationRequestBody requestBody = new NewOpenMetadataClassificationRequestBody(metadataSourceOptions);

        requestBody.setProperties(properties);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID,
                                        classificationName);
    }


    /**
     * Update the properties of a classification that is currently attached to a specific metadata element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param classificationName     unique name of the classification to update
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties             new properties for the classification
     *
     * @throws InvalidParameterException  the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                    valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void reclassifyMetadataElementInStore(String            userId,
                                                 String            metadataElementGUID,
                                                 String            classificationName,
                                                 UpdateOptions     updateOptions,
                                                 ElementProperties properties) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        final String methodName                  = "reclassifyMetadataElementInStore";
        final String guidParameterName           = "metadataElementGUID";
        final String classificationParameterName = "classificationName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/classifications/{3}/update-properties";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        UpdatePropertiesRequestBody requestBody = new UpdatePropertiesRequestBody(updateOptions);

        requestBody.setProperties(properties);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID,
                                        classificationName);
    }


    /**
     * Update the effectivity dates of a specific classification attached to a metadata element.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param classificationName     unique name of the classification to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom          the date when this element is active - null for active now
     * @param effectiveTo            the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void updateClassificationEffectivityInStore(String                userId,
                                                       String                metadataElementGUID,
                                                       String                classificationName,
                                                       MetadataSourceOptions metadataSourceOptions,
                                                       Date                  effectiveFrom,
                                                       Date                  effectiveTo) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        final String methodName                  = "updateClassificationEffectivityInStore";
        final String guidParameterName           = "metadataElementGUID";
        final String classificationParameterName = "classificationName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/classifications/{3}/update-effectivity";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        UpdateEffectivityDatesRequestBody requestBody = new UpdateEffectivityDatesRequestBody(metadataSourceOptions);

        requestBody.setEffectiveFrom(effectiveFrom);
        requestBody.setEffectiveTo(effectiveTo);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID,
                                        classificationName);
    }


    /**
     * Remove the named classification from a specific metadata element.
     *
     * @param userId                 caller's userId
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param classificationName     unique name of the classification to remove
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier or classification name is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public void declassifyMetadataElementInStore(String                userId,
                                                 String                metadataElementGUID,
                                                 String                classificationName,
                                                 MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        final String methodName                  = "declassifyMetadataElementInStore";
        final String guidParameterName           = "metadataElementGUID";
        final String classificationParameterName = "classificationName";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-elements/{2}/classifications/{3}/delete";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        MetadataSourceRequestBody requestBody = new MetadataSourceRequestBody(metadataSourceOptions);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        metadataElementGUID,
                                        classificationName);
    }


    /**
     * Create a relationship between two metadata elements.  It is important to put the right element at each end of the relationship
     * according to the type definition since this will affect how the relationship is interpreted.
     *
     * @param userId caller's userId
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties the properties of the relationship
     *
     * @return unique identifier of the new relationship
     *
     * @throws InvalidParameterException  the unique identifier's of the metadata elements are null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    @Override
    public String createRelatedElementsInStore(String                userId,
                                               String                relationshipTypeName,
                                               String                metadataElement1GUID,
                                               String                metadataElement2GUID,
                                               MakeAnchorOptions     makeAnchorOptions,
                                               NewElementProperties  properties) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String methodName               = "createRelatedElementsInStore";
        final String elementTypeParameterName = "relationshipTypeName";
        final String end1ParameterName        = "metadataElement1GUID";
        final String end2ParameterName        = "metadataElement2GUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(relationshipTypeName, elementTypeParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement1GUID, end1ParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement2GUID, end2ParameterName, methodName);

        NewRelatedElementsRequestBody requestBody = new NewRelatedElementsRequestBody(makeAnchorOptions);

        requestBody.setTypeName(relationshipTypeName);
        requestBody.setMetadataElement1GUID(metadataElement1GUID);
        requestBody.setMetadataElement2GUID(metadataElement2GUID);
        requestBody.setProperties(properties);

        GUIDResponse restResult = restClient.callGUIDPostRESTCall(methodName,
                                                                  urlTemplate,
                                                                  requestBody,
                                                                  serverName,
                                                                  userId);

        return restResult.getGUID();
    }


    /**
     * Update the properties associated with a relationship.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to update
     * @param updateOptions provides a structure for the additional options when updating a relationship.
     * @param properties new properties for the relationship
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateRelationshipInStore(String            userId,
                                          String            relationshipGUID,
                                          UpdateOptions     updateOptions,
                                          ElementProperties properties) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        final String methodName = "updateRelationshipInStore";
        final String guidParameterName = "relationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/update-properties";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        UpdatePropertiesRequestBody requestBody = new UpdatePropertiesRequestBody(updateOptions);

        requestBody.setProperties(properties);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Update all relationships of a particular type between two metadata elements.
     *
     * @param userId caller's userId
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param updateOptions provides a structure for the additional options when updating a relationship.
     * @param properties new properties for the relationship
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void updateRelatedElementsInStore(String            userId,
                                             String            relationshipTypeName,
                                             String            metadataElement1GUID,
                                             String            metadataElement2GUID,
                                             UpdateOptions     updateOptions,
                                             ElementProperties properties) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String methodName = "updateRelatedElementsInStore";
        final String end1GUIDParameterName = "metadataElement1GUID";
        final String end2GUIDParameterName = "metadataElement2GUID";
        final String relationshipTypeNameParameterName = "relationshipTypeName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(relationshipTypeName, relationshipTypeNameParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement1GUID, end1GUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement2GUID, end2GUIDParameterName, methodName);

        QueryOptions queryOptions = new QueryOptions(updateOptions);

        OpenMetadataRelationshipList relationshipList = this.getMetadataElementRelationships(userId,
                                                                                             metadataElement1GUID,
                                                                                             metadataElement2GUID,
                                                                                             relationshipTypeName,
                                                                                             queryOptions);

        if ((relationshipList != null) && (relationshipList.getRelationships() != null))
        {
            for (OpenMetadataRelationship relationship : relationshipList.getRelationships())
            {
                if (relationship != null)
                {
                    if ((metadataElement1GUID.equals(relationship.getElementGUIDAtEnd1())) && (metadataElement2GUID.equals(relationship.getElementGUIDAtEnd2())))
                    {
                        this.updateRelationshipInStore(userId,
                                                       relationship.getRelationshipGUID(),
                                                       updateOptions,
                                                       properties);
                    }
                }
            }
        }
    }


    /**
     * Update the effectivity dates of a specific relationship between metadata elements.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public  void updateRelationshipEffectivityInStore(String                userId,
                                                      String                relationshipGUID,
                                                      MetadataSourceOptions metadataSourceOptions,
                                                      Date                  effectiveFrom,
                                                      Date                  effectiveTo) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        final String methodName = "updateRelatedElementsEffectivityInStore";
        final String guidParameterName = "relationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/update-effectivity";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        UpdateEffectivityDatesRequestBody requestBody = new UpdateEffectivityDatesRequestBody(metadataSourceOptions);

        requestBody.setEffectiveFrom(effectiveFrom);
        requestBody.setEffectiveTo(effectiveTo);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Delete a relationship between two metadata elements.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to delete
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void deleteRelationshipInStore(String        userId,
                                          String        relationshipGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        final String methodName = "deleteRelationshipInStore";
        final String guidParameterName = "relationshipGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/related-elements/{2}/delete";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        OpenMetadataDeleteRequestBody requestBody = new OpenMetadataDeleteRequestBody(deleteOptions);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        requestBody,
                                        serverName,
                                        userId,
                                        relationshipGUID);
    }


    /**
     * Delete all relationships of a particular type between two metadata elements.
     *
     * @param userId caller's userId
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    @Override
    public void detachRelatedElementsInStore(String        userId,
                                             String        relationshipTypeName,
                                             String        metadataElement1GUID,
                                             String        metadataElement2GUID,
                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        final String methodName = "detachRelatedElementsInStore";
        final String end1GUIDParameterName = "metadataElement1GUID";
        final String end2GUIDParameterName = "metadataElement2GUID";
        final String relationshipTypeNameParameterName = "relationshipTypeName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(relationshipTypeName, relationshipTypeNameParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement1GUID, end1GUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement2GUID, end2GUIDParameterName, methodName);

        QueryOptions queryOptions = new QueryOptions(deleteOptions);

        /*
         * The caller has named both ends, so the relationship is found even when one of them is only visible to
         * lineage queries - for example, an element that was deleted while it had lineage becomes a Memento
         * and keeps its relationships.  Without this, the lookup skipped such a relationship and the detach
         * returned normally without removing it.
         */
        queryOptions.setForLineage(true);

        OpenMetadataRelationshipList relationshipList = this.getMetadataElementRelationships(userId,
                                                                                             metadataElement1GUID,
                                                                                             metadataElement2GUID,
                                                                                             relationshipTypeName,
                                                                                             queryOptions);

        if ((relationshipList != null) && (relationshipList.getRelationships() != null))
        {
            for (OpenMetadataRelationship relationship : relationshipList.getRelationships())
            {
                if (relationship != null)
                {
                    if ((metadataElement1GUID.equals(relationship.getElementGUIDAtEnd1())) && (metadataElement2GUID.equals(relationship.getElementGUIDAtEnd2())))
                    {
                        this.deleteRelationshipInStore(userId,
                                                       relationship.getRelationshipGUID(),
                                                       deleteOptions);
                    }
                }
            }
        }
    }


    /**
     * Create or update the translation for a particular language/locale for a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param initialClassifications    map of classifications to add to the new action
     * @param translationDetail properties of the translation
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public void setTranslation(String            userId,
                               String            elementGUID,
                               Map<String, ClassificationProperties> initialClassifications,
                               TranslationDetailProperties translationDetail) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String methodName = "setTranslation";
        final String elementGUIDParameterName = "elementGUID";
        final String translationDetailParameterName = "translationDetail";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/multi-language/set-translation/{2}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, elementGUIDParameterName, methodName);
        invalidParameterHandler.validateObject(translationDetail, translationDetailParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        translationDetail,
                                        serverName,
                                        userId,
                                        elementGUID);
    }


    /**
     * Remove the translation for a particular language/locale for a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param language language requested
     * @param locale optional locale to qualify which translation if there are multiple translations for the language.
     *
     * @throws InvalidParameterException  the language is null or not known or not unique (add locale)
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public void clearTranslation(String userId,
                                 String elementGUID,
                                 String language,
                                 String locale) throws InvalidParameterException,
                                                       UserNotAuthorizedException,
                                                       PropertyServerException
    {
        final String methodName = "clearTranslation";
        final String elementGUIDParameterName = "elementGUID";
        final String languageParameterName = "language";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/multi-language/clear-translation/{2}?language={3}&locale={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, elementGUIDParameterName, methodName);
        invalidParameterHandler.validateName(language, languageParameterName, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        urlTemplate,
                                        new NullRequestBody(),
                                        serverName,
                                        userId,
                                        elementGUID,
                                        language,
                                        locale);
    }


    /**
     * Retrieve the translation for the matching language/locale.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param language language requested
     * @param locale optional locale to qualify which translation if there are multiple translations for the language.
     *
     * @return the properties of the translation or null if there is none
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public TranslationDetailProperties getTranslation(String userId,
                                                      String elementGUID,
                                                      String language,
                                                      String locale) throws InvalidParameterException,
                                                                  UserNotAuthorizedException,
                                                                  PropertyServerException
    {
        final String methodName = "getTranslation";
        final String elementGUIDParameterName = "elementGUID";
        final String languageParameterName = "language";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/multi-language/get-translation/{2}?language={3}&locale={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, elementGUIDParameterName, methodName);
        invalidParameterHandler.validateName(language, languageParameterName, methodName);

        TranslationDetailResponse response = restClient.callTranslationDetailGetRESTCall(methodName,
                                                                                         urlTemplate,
                                                                                         serverName,
                                                                                         userId,
                                                                                         elementGUID,
                                                                                         language,
                                                                                         locale);

        return response.getElement();
    }


    /**
     * Retrieve all translations associated with a metadata element.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier of the element that this translation is related to
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return
     *
     * @return list of translation properties or null if there are none
     *
     * @throws InvalidParameterException  the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the service is not able to access the element
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    @Override
    public List<TranslationDetailProperties> getTranslations(String userId,
                                                             String elementGUID,
                                                             int    startFrom,
                                                             int    pageSize) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        final String methodName = "getTranslations";
        final String elementGUIDParameterName = "elementGUID";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/multi-language/get-translations/{2}?startFrom={3}&pageSize={4}";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        /*
         * A GET carries no request body.  The parameters after the URL template are the values substituted
         * into it, so an extra argument here shifts every one of them along by a place.
         */
        TranslationListResponse response = restClient.callTranslationListGetRESTCall(methodName,
                                                                                     urlTemplate,
                                                                                     serverName,
                                                                                     userId,
                                                                                     elementGUID,
                                                                                     startFrom,
                                                                                     pageSize);

        return response.getElements();
    }


    /*
     * Work with specification.
     */


    /**
     * Retrieve the reference data for this element.
     *
     * @param userId calling user
     * @param elementGUID element to query
     * @return map of reference data
     * @throws InvalidParameterException bad parameter
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization issue
     */
    @Override
    public Map<String, List<SpecificationProperty>> getSpecification(String userId,
                                                                     String elementGUID) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        RelatedMetadataElementList refDataElements = this.getRelatedMetadataElements(userId,
                                                                                     elementGUID,
                                                                                     1,
                                                                                     OpenMetadataType.SPECIFICATION_PROPERTY_ASSIGNMENT_RELATIONSHIP.typeName,
                                                                                     new QueryOptions());

        if ((refDataElements != null) && (refDataElements.getElementList() != null))
        {
            SpecificationPropertyConverter<SpecificationProperty> converter = new SpecificationPropertyConverter<>(propertyHelper,
                                                                                                                   "OMF",
                                                                                                                   serverName);

            return converter.getSpecificationFromOMF(refDataElements.getElementList());
        }

        return null;
    }


    /**
     * Return the changes made to open metadata since a watermark, oldest first.  Each change is a new version of
     * an element, relationship or classification.  The result includes the watermark to pass on the next
     * request, so that the caller can follow the changes without missing or repeating one.  A change that
     * alters what was previously understood to be true - a restore, an element marked as superseded, or
     * effectivity dates set in the past - is marked as a restatement.
     * <br><br>
     * A change appears once it has settled, which is a few seconds after it was made.  Purged elements,
     * relationships and classifications do not appear: a purge leaves nothing behind.
     *
     * @param userId caller's userId
     * @param watermark the nextWatermark returned by the previous request - null to start from the earliest change
     * @param toTime the time to stop at - null for all the changes that have settled
     * @param maxChanges the number of changes wanted - 0 for the default.  More are returned if more changes
     *                   than this were made at the same time.
     * @return the changes and the next watermark
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store, or it does not keep the versions
     *                                 of its elements
     */
    @Override
    public OpenMetadataChangeList getMetadataChanges(String userId,
                                                     Date   watermark,
                                                     Date   toTime,
                                                     int    maxChanges) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        final String methodName  = "getMetadataChanges";
        final String urlTemplate = serverPlatformURLRoot + "/servers/{0}/open-metadata/access-services/open-metadata-store/users/{1}/metadata-changes/since-watermark";

        invalidParameterHandler.validateUserId(userId, methodName);

        MetadataChangesRequestBody requestBody = new MetadataChangesRequestBody();

        requestBody.setWatermark(watermark);
        requestBody.setToTime(toTime);
        requestBody.setMaxChanges(maxChanges);

        MetadataChangesResponse restResult = restClient.callMetadataChangesPostRESTCall(methodName,
                                                                                        urlTemplate,
                                                                                        requestBody,
                                                                                        serverName,
                                                                                        userId);

        return restResult.getChangeList();
    }
}
