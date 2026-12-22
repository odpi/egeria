/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.FolderLayoutHandler;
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

import java.util.List;
import java.util.Map;

/**
 * Provides services for connectors to work with the specification of a standard layout for the files and
 * directories beneath a data folder.
 */
public class FolderLayoutClient extends ConnectorContextClientBase
{
    private final FolderLayoutHandler folderLayoutHandler;


    /**
     * Constructor for connector context client.
     *
     * @param parentContext connector's context
     * @param localServerName local server where this client is running - used for error handling
     * @param localServiceName local service that his connector is hosted by - used for error handling
     * @param connectorUserId the userId to use with all requests for open metadata
     * @param connectorGUID the unique identifier that represents this connector in open metadata
     * @param externalSourceGUID unique identifier of the software server capability for the source of metadata
     * @param externalSourceName unique name of the software server capability for the source of metadata
     * @param openMetadataClient client to access the open metadata store
     * @param auditLog logging destination
     * @param maxPageSize max number of elements that can be returned on a query
     */
    public FolderLayoutClient(ConnectorContextBase     parentContext,
                              String                   localServerName,
                              String                   localServiceName,
                              String                   connectorUserId,
                              String                   connectorGUID,
                              String                   externalSourceGUID,
                              String                   externalSourceName,
                              OpenMetadataClient       openMetadataClient,
                              AuditLog                 auditLog,
                              int                      maxPageSize)
    {
        super(parentContext, localServerName, localServiceName, connectorUserId, connectorGUID, externalSourceGUID, externalSourceName, auditLog, maxPageSize);

        this.folderLayoutHandler = new FolderLayoutHandler(localServerName, auditLog, localServiceName, openMetadataClient);
    }


    /**
     * Create a new data folder layout specification.
     *
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties for the new element
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createDataFolderLayoutSpecification(NewElementOptions                       newElementOptions,
                                                      Map<String, ClassificationProperties>   initialClassifications,
                                                      DataFolderLayoutSpecificationProperties properties,
                                                      RelationshipProperties                  parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                                   PropertyServerException,
                                                                                                                                   UserNotAuthorizedException
    {
        String elementGUID = folderLayoutHandler.createDataFolderLayoutSpecification(connectorUserId, newElementOptions, initialClassifications, properties, parentRelationshipProperties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementCreation(elementGUID);
        }

        return elementGUID;
    }


    /**
     * Create a new metadata element to represent a data folder layout specification using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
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
    public String createDataFolderLayoutSpecificationFromTemplate(TemplateOptions                       templateOptions,
                                                                  String                                templateGUID,
                                                                  EntityProperties                      replacementProperties,
                                                                  Map<String, ClassificationProperties> replacementClassifications,
                                                                  Map<String, String>                   placeholderProperties,
                                                                  RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                                             UserNotAuthorizedException,
                                                                                                                                             PropertyServerException
    {
        String elementGUID = folderLayoutHandler.createDataFolderLayoutSpecificationFromTemplate(connectorUserId, templateOptions, templateGUID, replacementProperties, replacementClassifications, placeholderProperties, parentRelationshipProperties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementCreation(elementGUID);
        }

        return elementGUID;
    }


    /**
     * Update the properties of a data folder layout specification.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element
     * @param properties properties for the element
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateDataFolderLayoutSpecification(String                                  dataFolderLayoutSpecificationGUID,
                                                       UpdateOptions                           updateOptions,
                                                       DataFolderLayoutSpecificationProperties properties) throws InvalidParameterException,
                                                                                                                  PropertyServerException,
                                                                                                                  UserNotAuthorizedException
    {
        boolean updateOccurred = folderLayoutHandler.updateDataFolderLayoutSpecification(connectorUserId, dataFolderLayoutSpecificationGUID, updateOptions, properties);

        if ((updateOccurred) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementUpdate(dataFolderLayoutSpecificationGUID);
        }

        return updateOccurred;
    }


    /**
     * Delete a data folder layout specification.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteDataFolderLayoutSpecification(String        dataFolderLayoutSpecificationGUID,
                                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        folderLayoutHandler.deleteDataFolderLayoutSpecification(connectorUserId, dataFolderLayoutSpecificationGUID, deleteOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementDelete(dataFolderLayoutSpecificationGUID);
        }
    }


    /**
     * Returns the list of data folder layout specifications with a particular name.
     *
     * @param name name of the element to return - match is full text match in qualified name, identifier, display name
     * @param queryOptions multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDataFolderLayoutSpecificationsByName(String       name,
                                                                                 QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                                   PropertyServerException,
                                                                                                                   UserNotAuthorizedException
    {
        return folderLayoutHandler.getDataFolderLayoutSpecificationsByName(connectorUserId, name, queryOptions);
    }


    /**
     * Return the properties of a specific data folder layout specification.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getDataFolderLayoutSpecificationByGUID(String     dataFolderLayoutSpecificationGUID,
                                                                          GetOptions getOptions) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        return folderLayoutHandler.getDataFolderLayoutSpecificationByGUID(connectorUserId, dataFolderLayoutSpecificationGUID, getOptions);
    }


    /**
     * Retrieve the list of data folder layout specifications that contain the search string.
     *
     * @param searchString string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> findDataFolderLayoutSpecifications(String        searchString,
                                                                            SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                                UserNotAuthorizedException,
                                                                                                                PropertyServerException
    {
        return folderLayoutHandler.findDataFolderLayoutSpecifications(connectorUserId, searchString, searchOptions);
    }


    /**
     * Create a new path segment specification.
     *
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties for the new element
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createPathSegmentSpecification(NewElementOptions                     newElementOptions,
                                                 Map<String, ClassificationProperties> initialClassifications,
                                                 PathSegmentSpecificationProperties    properties,
                                                 RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                            PropertyServerException,
                                                                                                                            UserNotAuthorizedException
    {
        String elementGUID = folderLayoutHandler.createPathSegmentSpecification(connectorUserId, newElementOptions, initialClassifications, properties, parentRelationshipProperties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementCreation(elementGUID);
        }

        return elementGUID;
    }


    /**
     * Create a new metadata element to represent a path segment specification using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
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
    public String createPathSegmentSpecificationFromTemplate(TemplateOptions                       templateOptions,
                                                             String                                templateGUID,
                                                             EntityProperties                      replacementProperties,
                                                             Map<String, ClassificationProperties> replacementClassifications,
                                                             Map<String, String>                   placeholderProperties,
                                                             RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                                        UserNotAuthorizedException,
                                                                                                                                        PropertyServerException
    {
        String elementGUID = folderLayoutHandler.createPathSegmentSpecificationFromTemplate(connectorUserId, templateOptions, templateGUID, replacementProperties, replacementClassifications, placeholderProperties, parentRelationshipProperties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementCreation(elementGUID);
        }

        return elementGUID;
    }


    /**
     * Update the properties of a path segment specification.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element
     * @param properties properties for the element
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updatePathSegmentSpecification(String                             pathSegmentSpecificationGUID,
                                                  UpdateOptions                      updateOptions,
                                                  PathSegmentSpecificationProperties properties) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        boolean updateOccurred = folderLayoutHandler.updatePathSegmentSpecification(connectorUserId, pathSegmentSpecificationGUID, updateOptions, properties);

        if ((updateOccurred) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementUpdate(pathSegmentSpecificationGUID);
        }

        return updateOccurred;
    }


    /**
     * Delete a path segment specification.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deletePathSegmentSpecification(String        pathSegmentSpecificationGUID,
                                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        folderLayoutHandler.deletePathSegmentSpecification(connectorUserId, pathSegmentSpecificationGUID, deleteOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementDelete(pathSegmentSpecificationGUID);
        }
    }


    /**
     * Returns the list of path segment specifications with a particular name.
     *
     * @param name name of the element to return - match is full text match in qualified name, identifier, display name, name pattern
     * @param queryOptions multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getPathSegmentSpecificationsByName(String       name,
                                                                            QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                              PropertyServerException,
                                                                                                              UserNotAuthorizedException
    {
        return folderLayoutHandler.getPathSegmentSpecificationsByName(connectorUserId, name, queryOptions);
    }


    /**
     * Return the properties of a specific path segment specification.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getPathSegmentSpecificationByGUID(String     pathSegmentSpecificationGUID,
                                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        return folderLayoutHandler.getPathSegmentSpecificationByGUID(connectorUserId, pathSegmentSpecificationGUID, getOptions);
    }


    /**
     * Retrieve the list of path segment specifications that contain the search string.
     *
     * @param searchString string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> findPathSegmentSpecifications(String        searchString,
                                                                       SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        return folderLayoutHandler.findPathSegmentSpecifications(connectorUserId, searchString, searchOptions);
    }


    /**
     * Attach a data folder layout specification to a path segment specification that it declares.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathGrammar(String                dataFolderLayoutSpecificationGUID,
                                String                pathSegmentSpecificationGUID,
                                MakeAnchorOptions     makeAnchorOptions,
                                PathGrammarProperties relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        folderLayoutHandler.linkPathGrammar(connectorUserId, dataFolderLayoutSpecificationGUID, pathSegmentSpecificationGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a data folder layout specification from a path segment specification that it declares.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathGrammar(String        dataFolderLayoutSpecificationGUID,
                                  String        pathSegmentSpecificationGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        folderLayoutHandler.detachPathGrammar(connectorUserId, dataFolderLayoutSpecificationGUID, pathSegmentSpecificationGUID, deleteOptions);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
     *
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAllowedPathSegment(String                       folderGUID,
                                       String                       pathSegmentSpecificationGUID,
                                       MakeAnchorOptions            makeAnchorOptions,
                                       AllowedPathSegmentProperties relationshipProperties) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        folderLayoutHandler.linkAllowedPathSegment(connectorUserId, folderGUID, pathSegmentSpecificationGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is allowed directly inside it.
     *
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAllowedPathSegment(String        folderGUID,
                                         String        pathSegmentSpecificationGUID,
                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        folderLayoutHandler.detachAllowedPathSegment(connectorUserId, folderGUID, pathSegmentSpecificationGUID, deleteOptions);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
     *
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkRequiredPathSegment(String                        folderGUID,
                                        String                        pathSegmentSpecificationGUID,
                                        MakeAnchorOptions             makeAnchorOptions,
                                        RequiredPathSegmentProperties relationshipProperties) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        folderLayoutHandler.linkRequiredPathSegment(connectorUserId, folderGUID, pathSegmentSpecificationGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is required directly inside it.
     *
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachRequiredPathSegment(String        folderGUID,
                                          String        pathSegmentSpecificationGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        folderLayoutHandler.detachRequiredPathSegment(connectorUserId, folderGUID, pathSegmentSpecificationGUID, deleteOptions);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.
     *
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkUncheckedPathSegment(String                         folderGUID,
                                         String                         pathSegmentSpecificationGUID,
                                         MakeAnchorOptions              makeAnchorOptions,
                                         UncheckedPathSegmentProperties relationshipProperties) throws InvalidParameterException,
                                                                                                       PropertyServerException,
                                                                                                       UserNotAuthorizedException
    {
        folderLayoutHandler.linkUncheckedPathSegment(connectorUserId, folderGUID, pathSegmentSpecificationGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is not checked inside it.
     *
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachUncheckedPathSegment(String        folderGUID,
                                           String        pathSegmentSpecificationGUID,
                                           DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        folderLayoutHandler.detachUncheckedPathSegment(connectorUserId, folderGUID, pathSegmentSpecificationGUID, deleteOptions);
    }


    /**
     * Attach a path segment specification to the data field that describes one of the tokens in its name pattern.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathSegmentToken(String                     pathSegmentSpecificationGUID,
                                     String                     dataFieldGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     PathSegmentTokenProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        folderLayoutHandler.linkPathSegmentToken(connectorUserId, pathSegmentSpecificationGUID, dataFieldGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a path segment specification from a data field that describes one of the tokens in its name pattern.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathSegmentToken(String        pathSegmentSpecificationGUID,
                                       String        dataFieldGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        folderLayoutHandler.detachPathSegmentToken(connectorUserId, pathSegmentSpecificationGUID, dataFieldGUID, deleteOptions);
    }


    /**
     * Attach a path segment specification for a file to the data structure that describes the fields that the content of the file must have.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathSegmentContent(String                     pathSegmentSpecificationGUID,
                                     String                     dataStructureGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     PathSegmentContentProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        folderLayoutHandler.linkPathSegmentContent(connectorUserId, pathSegmentSpecificationGUID, dataStructureGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a path segment specification for a file from a data structure that describes the fields that the content of the file must have.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathSegmentContent(String        pathSegmentSpecificationGUID,
                                       String        dataStructureGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        folderLayoutHandler.detachPathSegmentContent(connectorUserId, pathSegmentSpecificationGUID, dataStructureGUID, deleteOptions);
    }


    /**
     * Attach a data field to a data value that is a value of the data field.
     *
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDataFieldValue(String                   dataFieldGUID,
                                   String                   dataValueGUID,
                                   MakeAnchorOptions        makeAnchorOptions,
                                   DataFieldValueProperties relationshipProperties) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        folderLayoutHandler.linkDataFieldValue(connectorUserId, dataFieldGUID, dataValueGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a data field from a data value that is a value of the data field.
     *
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataFieldValue(String        dataFieldGUID,
                                     String        dataValueGUID,
                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        folderLayoutHandler.detachDataFieldValue(connectorUserId, dataFieldGUID, dataValueGUID, deleteOptions);
    }


    /**
     * Attach a data folder layout specification to a data folder layout specification that it extends.
     *
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDataFolderLayoutExtension(String                              extensionSpecificationGUID,
                                              String                              baseSpecificationGUID,
                                              MakeAnchorOptions                   makeAnchorOptions,
                                              DataFolderLayoutExtensionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException
    {
        folderLayoutHandler.linkDataFolderLayoutExtension(connectorUserId, extensionSpecificationGUID, baseSpecificationGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a data folder layout specification from a data folder layout specification that it extends.
     *
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataFolderLayoutExtension(String        extensionSpecificationGUID,
                                                String        baseSpecificationGUID,
                                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        folderLayoutHandler.detachDataFolderLayoutExtension(connectorUserId, extensionSpecificationGUID, baseSpecificationGUID, deleteOptions);
    }


    /**
     * Attach a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.
     *
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDataFolderLayoutDefinition(String                               governanceDefinitionGUID,
                                               String                               dataFolderLayoutSpecificationGUID,
                                               MakeAnchorOptions                    makeAnchorOptions,
                                               DataFolderLayoutDefinitionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                                   PropertyServerException,
                                                                                                                   UserNotAuthorizedException
    {
        folderLayoutHandler.linkDataFolderLayoutDefinition(connectorUserId, governanceDefinitionGUID, dataFolderLayoutSpecificationGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a governance definition from a data folder layout specification that it requires.
     *
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataFolderLayoutDefinition(String        governanceDefinitionGUID,
                                                 String        dataFolderLayoutSpecificationGUID,
                                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        folderLayoutHandler.detachDataFolderLayoutDefinition(connectorUserId, governanceDefinitionGUID, dataFolderLayoutSpecificationGUID, deleteOptions);
    }


    /**
     * Attach a data folder layout specification to a directory schema type whose path names were matched against it.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkDirectorySchemaTypeDefinition(String                                  dataFolderLayoutSpecificationGUID,
                                                  String                                  directorySchemaTypeGUID,
                                                  MakeAnchorOptions                       makeAnchorOptions,
                                                  DirectorySchemaTypeDefinitionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                                         PropertyServerException,
                                                                                                                         UserNotAuthorizedException
    {
        folderLayoutHandler.linkDirectorySchemaTypeDefinition(connectorUserId, dataFolderLayoutSpecificationGUID, directorySchemaTypeGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a data folder layout specification from a directory schema type whose path names were matched against it.
     *
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDirectorySchemaTypeDefinition(String        dataFolderLayoutSpecificationGUID,
                                                    String        directorySchemaTypeGUID,
                                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        folderLayoutHandler.detachDirectorySchemaTypeDefinition(connectorUserId, dataFolderLayoutSpecificationGUID, directorySchemaTypeGUID, deleteOptions);
    }


    /**
     * Attach a path segment specification to a path segment attribute that describes files or directories that match it.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param makeAnchorOptions options to control access to open metadata
     * @param relationshipProperties description of the relationship
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPathSegmentDefinition(String                          pathSegmentSpecificationGUID,
                                          String                          pathSegmentAttributeGUID,
                                          MakeAnchorOptions               makeAnchorOptions,
                                          PathSegmentDefinitionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        folderLayoutHandler.linkPathSegmentDefinition(connectorUserId, pathSegmentSpecificationGUID, pathSegmentAttributeGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a path segment specification from a path segment attribute that describes files or directories that match it.
     *
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param deleteOptions options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPathSegmentDefinition(String        pathSegmentSpecificationGUID,
                                            String        pathSegmentAttributeGUID,
                                            DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        folderLayoutHandler.detachPathSegmentDefinition(connectorUserId, pathSegmentSpecificationGUID, pathSegmentAttributeGUID, deleteOptions);
    }
}
