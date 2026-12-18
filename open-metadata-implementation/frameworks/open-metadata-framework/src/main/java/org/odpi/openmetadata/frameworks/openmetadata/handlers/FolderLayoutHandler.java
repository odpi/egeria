/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.EntityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.AllowedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFieldValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutExtensionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DirectorySchemaTypeDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathGrammarProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentDefinitionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentContentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentTokenProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.RequiredPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.UncheckedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Folder layout handler describes how to maintain and query the specification of a standard layout for the files
 * and directories beneath a data folder.  A layout is a DataFolderLayoutSpecification with a PathSegmentSpecification
 * for each kind of file or directory.  The relationships between them say which names are allowed, which are
 * required and which are not checked.  They are typically organized in a data dictionary (supported with the
 * collection manager).
 * <br><br>
 * The handler works with two types of element.  Each request is limited to the type that its name refers to, unless
 * the caller supplies a type name in the options.
 */
public class FolderLayoutHandler extends OpenMetadataHandlerBase
{
    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param serviceName            local service name
     * @param openMetadataClient     access to open metadata
     */
    public FolderLayoutHandler(String             localServerName,
                               AuditLog           auditLog,
                               String             serviceName,
                               OpenMetadataClient openMetadataClient)
    {
        super(localServerName, auditLog, serviceName, openMetadataClient, OpenMetadataType.AUTHORED_REFERENCEABLE.typeName);
    }


    /**
     * Create a new data folder layout specification.
     *
     * @param userId userId of the user making the request
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties for the new element
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createDataFolderLayoutSpecification(String                                  userId,
                                                      NewElementOptions                       newElementOptions,
                                                      Map<String, ClassificationProperties>   initialClassifications,
                                                      DataFolderLayoutSpecificationProperties properties,
                                                      RelationshipProperties                  parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                                   PropertyServerException,
                                                                                                                                   UserNotAuthorizedException
    {
        final String methodName = "createDataFolderLayoutSpecification";

        return super.createNewElement(userId,
                                      newElementOptions,
                                      initialClassifications,
                                      properties,
                                      parentRelationshipProperties,
                                      methodName);
    }


    /**
     * Create a new metadata element to represent a data folder layout specification using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param userId userId of the user making the request
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the new metadata element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createDataFolderLayoutSpecificationFromTemplate(String                                userId,
                                                                  TemplateOptions                       templateOptions,
                                                                  String                                templateGUID,
                                                                  EntityProperties                      replacementProperties,
                                                                  Map<String, ClassificationProperties> replacementClassifications,
                                                                  Map<String, String>                   placeholderProperties,
                                                                  RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                                             UserNotAuthorizedException,
                                                                                                                                             PropertyServerException
    {
        /*
         * The handler works with two types of element, so the template must be of the right one.
         */
        TemplateOptions typedTemplateOptions = new TemplateOptions(templateOptions);

        if (typedTemplateOptions.getMetadataElementSubtypeName() == null)
        {
            typedTemplateOptions.setMetadataElementSubtypeName(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName);
        }

        return super.createElementFromTemplate(userId,
                                               typedTemplateOptions,
                                               templateGUID,
                                               replacementProperties,
                                               replacementClassifications,
                                               placeholderProperties,
                                               parentRelationshipProperties);
    }


    /**
     * Update the properties of a data folder layout specification.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element
     * @param properties properties for the element
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateDataFolderLayoutSpecification(String                                  userId,
                                                       String                                  dataFolderLayoutSpecificationGUID,
                                                       UpdateOptions                           updateOptions,
                                                       DataFolderLayoutSpecificationProperties properties) throws InvalidParameterException,
                                                                                                                  PropertyServerException,
                                                                                                                  UserNotAuthorizedException
    {
        final String methodName        = "updateDataFolderLayoutSpecification";
        final String guidParameterName = "dataFolderLayoutSpecificationGUID";

        return super.updateElement(userId,
                                   dataFolderLayoutSpecificationGUID,
                                   guidParameterName,
                                   updateOptions,
                                   properties,
                                   methodName);
    }


    /**
     * Delete a data folder layout specification.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteDataFolderLayoutSpecification(String        userId,
                                                    String        dataFolderLayoutSpecificationGUID,
                                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName        = "deleteDataFolderLayoutSpecification";
        final String guidParameterName = "dataFolderLayoutSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, guidParameterName, methodName);

        openMetadataClient.deleteMetadataElementInStore(userId, dataFolderLayoutSpecificationGUID, deleteOptions);
    }


    /**
     * Returns the list of data folder layout specifications with a particular name.
     *
     * @param userId userId of the user making the request
     * @param name name of the element to return - match is full text match in qualified name, identifier, display name
     * @param queryOptions multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDataFolderLayoutSpecificationsByName(String       userId,
                                                                                 String       name,
                                                                                 QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                                   PropertyServerException,
                                                                                                                   UserNotAuthorizedException
    {
        final String methodName = "getDataFolderLayoutSpecificationsByName";

        List<String> propertyNames = Arrays.asList(OpenMetadataProperty.QUALIFIED_NAME.name,
                                                   OpenMetadataProperty.IDENTIFIER.name,
                                                   OpenMetadataProperty.DISPLAY_NAME.name);

        QueryOptions typedQueryOptions = new QueryOptions(queryOptions);

        if (typedQueryOptions.getMetadataElementTypeName() == null)
        {
            typedQueryOptions.setMetadataElementTypeName(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName);
        }

        return super.getRootElementsByName(userId, name, propertyNames, typedQueryOptions, methodName);
    }


    /**
     * Return the properties of a specific data folder layout specification.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getDataFolderLayoutSpecificationByGUID(String     userId,
                                                                          String     dataFolderLayoutSpecificationGUID,
                                                                          GetOptions getOptions) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        final String methodName        = "getDataFolderLayoutSpecificationByGUID";
        final String guidParameterName = "dataFolderLayoutSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, guidParameterName, methodName);

        GetOptions typedGetOptions = new GetOptions(getOptions);

        if (typedGetOptions.getMetadataElementTypeName() == null)
        {
            typedGetOptions.setMetadataElementTypeName(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName);
        }

        return super.getRootElementByGUID(userId, dataFolderLayoutSpecificationGUID, typedGetOptions, methodName);
    }


    /**
     * Retrieve the list of data folder layout specifications that contain the search string.
     *
     * @param userId userId of the user making the request
     * @param searchString string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> findDataFolderLayoutSpecifications(String        userId,
                                                                            String        searchString,
                                                                            SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                                UserNotAuthorizedException,
                                                                                                                PropertyServerException
    {
        final String methodName = "findDataFolderLayoutSpecifications";

        SearchOptions typedSearchOptions = new SearchOptions(searchOptions);

        if (typedSearchOptions.getMetadataElementTypeName() == null)
        {
            typedSearchOptions.setMetadataElementTypeName(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName);
        }

        return super.findRootElements(userId, searchString, typedSearchOptions, methodName);
    }


    /**
     * Create a new path segment specification.
     *
     * @param userId userId of the user making the request
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties for the new element
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createPathSegmentSpecification(String                                userId,
                                                 NewElementOptions                     newElementOptions,
                                                 Map<String, ClassificationProperties> initialClassifications,
                                                 PathSegmentSpecificationProperties    properties,
                                                 RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                            PropertyServerException,
                                                                                                                            UserNotAuthorizedException
    {
        final String methodName = "createPathSegmentSpecification";

        return super.createNewElement(userId,
                                      newElementOptions,
                                      initialClassifications,
                                      properties,
                                      parentRelationshipProperties,
                                      methodName);
    }


    /**
     * Create a new metadata element to represent a path segment specification using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param userId userId of the user making the request
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the new metadata element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createPathSegmentSpecificationFromTemplate(String                                userId,
                                                             TemplateOptions                       templateOptions,
                                                             String                                templateGUID,
                                                             EntityProperties                      replacementProperties,
                                                             Map<String, ClassificationProperties> replacementClassifications,
                                                             Map<String, String>                   placeholderProperties,
                                                             RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                                        UserNotAuthorizedException,
                                                                                                                                        PropertyServerException
    {
        /*
         * The handler works with two types of element, so the template must be of the right one.
         */
        TemplateOptions typedTemplateOptions = new TemplateOptions(templateOptions);

        if (typedTemplateOptions.getMetadataElementSubtypeName() == null)
        {
            typedTemplateOptions.setMetadataElementSubtypeName(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName);
        }

        return super.createElementFromTemplate(userId,
                                               typedTemplateOptions,
                                               templateGUID,
                                               replacementProperties,
                                               replacementClassifications,
                                               placeholderProperties,
                                               parentRelationshipProperties);
    }


    /**
     * Update the properties of a path segment specification.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element
     * @param properties properties for the element
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updatePathSegmentSpecification(String                             userId,
                                                  String                             pathSegmentSpecificationGUID,
                                                  UpdateOptions                      updateOptions,
                                                  PathSegmentSpecificationProperties properties) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        final String methodName        = "updatePathSegmentSpecification";
        final String guidParameterName = "pathSegmentSpecificationGUID";

        return super.updateElement(userId,
                                   pathSegmentSpecificationGUID,
                                   guidParameterName,
                                   updateOptions,
                                   properties,
                                   methodName);
    }


    /**
     * Delete a path segment specification.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deletePathSegmentSpecification(String        userId,
                                               String        pathSegmentSpecificationGUID,
                                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "deletePathSegmentSpecification";
        final String guidParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, guidParameterName, methodName);

        openMetadataClient.deleteMetadataElementInStore(userId, pathSegmentSpecificationGUID, deleteOptions);
    }


    /**
     * Returns the list of path segment specifications with a particular name.
     *
     * @param userId userId of the user making the request
     * @param name name of the element to return - match is full text match in qualified name, identifier, display name, name pattern
     * @param queryOptions multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getPathSegmentSpecificationsByName(String       userId,
                                                                            String       name,
                                                                            QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                              PropertyServerException,
                                                                                                              UserNotAuthorizedException
    {
        final String methodName = "getPathSegmentSpecificationsByName";

        List<String> propertyNames = Arrays.asList(OpenMetadataProperty.QUALIFIED_NAME.name,
                                                   OpenMetadataProperty.IDENTIFIER.name,
                                                   OpenMetadataProperty.DISPLAY_NAME.name,
                                                   OpenMetadataProperty.NAME_PATTERN.name);

        QueryOptions typedQueryOptions = new QueryOptions(queryOptions);

        if (typedQueryOptions.getMetadataElementTypeName() == null)
        {
            typedQueryOptions.setMetadataElementTypeName(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName);
        }

        return super.getRootElementsByName(userId, name, propertyNames, typedQueryOptions, methodName);
    }


    /**
     * Return the properties of a specific path segment specification.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getPathSegmentSpecificationByGUID(String     userId,
                                                                     String     pathSegmentSpecificationGUID,
                                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "getPathSegmentSpecificationByGUID";
        final String guidParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, guidParameterName, methodName);

        GetOptions typedGetOptions = new GetOptions(getOptions);

        if (typedGetOptions.getMetadataElementTypeName() == null)
        {
            typedGetOptions.setMetadataElementTypeName(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName);
        }

        return super.getRootElementByGUID(userId, pathSegmentSpecificationGUID, typedGetOptions, methodName);
    }


    /**
     * Retrieve the list of path segment specifications that contain the search string.
     *
     * @param userId userId of the user making the request
     * @param searchString string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> findPathSegmentSpecifications(String        userId,
                                                                       String        searchString,
                                                                       SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        final String methodName = "findPathSegmentSpecifications";

        SearchOptions typedSearchOptions = new SearchOptions(searchOptions);

        if (typedSearchOptions.getMetadataElementTypeName() == null)
        {
            typedSearchOptions.setMetadataElementTypeName(OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName);
        }

        return super.findRootElements(userId, searchString, typedSearchOptions, methodName);
    }


    /**
     * Attach a data folder layout specification to a path segment specification that it declares.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathGrammar(String                userId,
                                String                dataFolderLayoutSpecificationGUID,
                                String                pathSegmentSpecificationGUID,
                                MakeAnchorOptions     makeAnchorOptions,
                                PathGrammarProperties relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkPathGrammar";
        final String end1GUIDParameterName = "dataFolderLayoutSpecificationGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName,
                                                        dataFolderLayoutSpecificationGUID,
                                                        pathSegmentSpecificationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data folder layout specification from a path segment specification that it declares.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathGrammar(String        userId,
                                  String        dataFolderLayoutSpecificationGUID,
                                  String        pathSegmentSpecificationGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String methodName            = "detachPathGrammar";
        final String end1GUIDParameterName = "dataFolderLayoutSpecificationGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName,
                                                        dataFolderLayoutSpecificationGUID,
                                                        pathSegmentSpecificationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
     *
     * @param userId userId of the user making the request
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAllowedPathSegment(String                       userId,
                                       String                       folderGUID,
                                       String                       pathSegmentSpecificationGUID,
                                       MakeAnchorOptions            makeAnchorOptions,
                                       AllowedPathSegmentProperties relationshipProperties) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName            = "linkAllowedPathSegment";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        pathSegmentSpecificationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is allowed directly inside it.
     *
     * @param userId userId of the user making the request
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAllowedPathSegment(String        userId,
                                         String        folderGUID,
                                         String        pathSegmentSpecificationGUID,
                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName            = "detachAllowedPathSegment";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        pathSegmentSpecificationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
     *
     * @param userId userId of the user making the request
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkRequiredPathSegment(String                        userId,
                                        String                        folderGUID,
                                        String                        pathSegmentSpecificationGUID,
                                        MakeAnchorOptions             makeAnchorOptions,
                                        RequiredPathSegmentProperties relationshipProperties) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkRequiredPathSegment";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        pathSegmentSpecificationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is required directly inside it.
     *
     * @param userId userId of the user making the request
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachRequiredPathSegment(String        userId,
                                          String        folderGUID,
                                          String        pathSegmentSpecificationGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        final String methodName            = "detachRequiredPathSegment";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        pathSegmentSpecificationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.
     *
     * @param userId userId of the user making the request
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkUncheckedPathSegment(String                         userId,
                                         String                         folderGUID,
                                         String                         pathSegmentSpecificationGUID,
                                         MakeAnchorOptions              makeAnchorOptions,
                                         UncheckedPathSegmentProperties relationshipProperties) throws InvalidParameterException,
                                                                                                       PropertyServerException,
                                                                                                       UserNotAuthorizedException
    {
        final String methodName            = "linkUncheckedPathSegment";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        pathSegmentSpecificationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is not checked inside it.
     *
     * @param userId userId of the user making the request
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachUncheckedPathSegment(String        userId,
                                           String        folderGUID,
                                           String        pathSegmentSpecificationGUID,
                                           DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String methodName            = "detachUncheckedPathSegment";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "pathSegmentSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        pathSegmentSpecificationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a path segment specification to the data field that describes one of the tokens in its name pattern.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathSegmentToken(String                     userId,
                                     String                     pathSegmentSpecificationGUID,
                                     String                     dataFieldGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     PathSegmentTokenProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkPathSegmentToken";
        final String end1GUIDParameterName = "pathSegmentSpecificationGUID";
        final String end2GUIDParameterName = "dataFieldGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataFieldGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName,
                                                        pathSegmentSpecificationGUID,
                                                        dataFieldGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a path segment specification from a data field that describes one of the tokens in its name pattern.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathSegmentToken(String        userId,
                                       String        pathSegmentSpecificationGUID,
                                       String        dataFieldGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName            = "detachPathSegmentToken";
        final String end1GUIDParameterName = "pathSegmentSpecificationGUID";
        final String end2GUIDParameterName = "dataFieldGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataFieldGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName,
                                                        pathSegmentSpecificationGUID,
                                                        dataFieldGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a path segment specification for a file to the data structure that describes the fields that the content of the file must have.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathSegmentContent(String                     userId,
                                     String                     pathSegmentSpecificationGUID,
                                     String                     dataStructureGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     PathSegmentContentProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkPathSegmentContent";
        final String end1GUIDParameterName = "pathSegmentSpecificationGUID";
        final String end2GUIDParameterName = "dataStructureGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataStructureGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP.typeName,
                                                        pathSegmentSpecificationGUID,
                                                        dataStructureGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a path segment specification for a file from a data structure that describes the fields that the content of the file must have.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathSegmentContent(String        userId,
                                       String        pathSegmentSpecificationGUID,
                                       String        dataStructureGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName            = "detachPathSegmentContent";
        final String end1GUIDParameterName = "pathSegmentSpecificationGUID";
        final String end2GUIDParameterName = "dataStructureGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataStructureGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP.typeName,
                                                        pathSegmentSpecificationGUID,
                                                        dataStructureGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a data field to a data value that is a value of the data field.
     *
     * @param userId userId of the user making the request
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDataFieldValue(String                   userId,
                                   String                   dataFieldGUID,
                                   String                   dataValueGUID,
                                   MakeAnchorOptions        makeAnchorOptions,
                                   DataFieldValueProperties relationshipProperties) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName            = "linkDataFieldValue";
        final String end1GUIDParameterName = "dataFieldGUID";
        final String end2GUIDParameterName = "dataValueGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataValueGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_FIELD_VALUE_RELATIONSHIP.typeName,
                                                        dataFieldGUID,
                                                        dataValueGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data field from a data value that is a value of the data field.
     *
     * @param userId userId of the user making the request
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataFieldValue(String        userId,
                                     String        dataFieldGUID,
                                     String        dataValueGUID,
                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName            = "detachDataFieldValue";
        final String end1GUIDParameterName = "dataFieldGUID";
        final String end2GUIDParameterName = "dataValueGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataValueGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_FIELD_VALUE_RELATIONSHIP.typeName,
                                                        dataFieldGUID,
                                                        dataValueGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a data folder layout specification to a data folder layout specification that it extends.
     *
     * @param userId userId of the user making the request
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDataFolderLayoutExtension(String                              userId,
                                              String                              extensionSpecificationGUID,
                                              String                              baseSpecificationGUID,
                                              MakeAnchorOptions                   makeAnchorOptions,
                                              DataFolderLayoutExtensionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException
    {
        final String methodName            = "linkDataFolderLayoutExtension";
        final String end1GUIDParameterName = "extensionSpecificationGUID";
        final String end2GUIDParameterName = "baseSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(extensionSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(baseSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP.typeName,
                                                        extensionSpecificationGUID,
                                                        baseSpecificationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data folder layout specification from a data folder layout specification that it extends.
     *
     * @param userId userId of the user making the request
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataFolderLayoutExtension(String        userId,
                                                String        extensionSpecificationGUID,
                                                String        baseSpecificationGUID,
                                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        final String methodName            = "detachDataFolderLayoutExtension";
        final String end1GUIDParameterName = "extensionSpecificationGUID";
        final String end2GUIDParameterName = "baseSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(extensionSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(baseSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP.typeName,
                                                        extensionSpecificationGUID,
                                                        baseSpecificationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.
     *
     * @param userId userId of the user making the request
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDataFolderLayoutDefinition(String                               userId,
                                               String                               governanceDefinitionGUID,
                                               String                               dataFolderLayoutSpecificationGUID,
                                               MakeAnchorOptions                    makeAnchorOptions,
                                               DataFolderLayoutDefinitionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                                   PropertyServerException,
                                                                                                                   UserNotAuthorizedException
    {
        final String methodName            = "linkDataFolderLayoutDefinition";
        final String end1GUIDParameterName = "governanceDefinitionGUID";
        final String end2GUIDParameterName = "dataFolderLayoutSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(governanceDefinitionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName,
                                                        governanceDefinitionGUID,
                                                        dataFolderLayoutSpecificationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a governance definition from a data folder layout specification that it requires.
     *
     * @param userId userId of the user making the request
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataFolderLayoutDefinition(String        userId,
                                                 String        governanceDefinitionGUID,
                                                 String        dataFolderLayoutSpecificationGUID,
                                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "detachDataFolderLayoutDefinition";
        final String end1GUIDParameterName = "governanceDefinitionGUID";
        final String end2GUIDParameterName = "dataFolderLayoutSpecificationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(governanceDefinitionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName,
                                                        governanceDefinitionGUID,
                                                        dataFolderLayoutSpecificationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a data folder layout specification to a directory schema type whose path names were matched against it.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDirectorySchemaTypeDefinition(String                                  userId,
                                                  String                                  dataFolderLayoutSpecificationGUID,
                                                  String                                  directorySchemaTypeGUID,
                                                  MakeAnchorOptions                       makeAnchorOptions,
                                                  DirectorySchemaTypeDefinitionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                                         PropertyServerException,
                                                                                                                         UserNotAuthorizedException
    {
        final String methodName            = "linkDirectorySchemaTypeDefinition";
        final String end1GUIDParameterName = "dataFolderLayoutSpecificationGUID";
        final String end2GUIDParameterName = "directorySchemaTypeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(directorySchemaTypeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP.typeName,
                                                        dataFolderLayoutSpecificationGUID,
                                                        directorySchemaTypeGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data folder layout specification from a directory schema type whose path names were matched against it.
     *
     * @param userId userId of the user making the request
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDirectorySchemaTypeDefinition(String        userId,
                                                    String        dataFolderLayoutSpecificationGUID,
                                                    String        directorySchemaTypeGUID,
                                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName            = "detachDirectorySchemaTypeDefinition";
        final String end1GUIDParameterName = "dataFolderLayoutSpecificationGUID";
        final String end2GUIDParameterName = "directorySchemaTypeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFolderLayoutSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(directorySchemaTypeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP.typeName,
                                                        dataFolderLayoutSpecificationGUID,
                                                        directorySchemaTypeGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a path segment specification to a path segment attribute that describes files or directories that match it.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathSegmentDefinition(String                          userId,
                                          String                          pathSegmentSpecificationGUID,
                                          String                          pathSegmentAttributeGUID,
                                          MakeAnchorOptions               makeAnchorOptions,
                                          PathSegmentDefinitionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        final String methodName            = "linkPathSegmentDefinition";
        final String end1GUIDParameterName = "pathSegmentSpecificationGUID";
        final String end2GUIDParameterName = "pathSegmentAttributeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentAttributeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName,
                                                        pathSegmentSpecificationGUID,
                                                        pathSegmentAttributeGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a path segment specification from a path segment attribute that describes files or directories that match it.
     *
     * @param userId userId of the user making the request
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathSegmentDefinition(String        userId,
                                            String        pathSegmentSpecificationGUID,
                                            String        pathSegmentAttributeGUID,
                                            DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName            = "detachPathSegmentDefinition";
        final String end1GUIDParameterName = "pathSegmentSpecificationGUID";
        final String end2GUIDParameterName = "pathSegmentAttributeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(pathSegmentSpecificationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(pathSegmentAttributeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName,
                                                        pathSegmentSpecificationGUID,
                                                        pathSegmentAttributeGUID,
                                                        deleteOptions);
    }
}
