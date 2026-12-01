/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.*;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.*;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Data field handler describes how to maintain and query data fields.
 * They are organized into specialized collections called data dictionaries and data specs (supported with the
 * collection manager).
 */
public class DataFieldHandler extends OpenMetadataHandlerBase
{
    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param serviceName            local service name
     * @param openMetadataClient     access to open metadata
     */
    public DataFieldHandler(String             localServerName,
                            AuditLog           auditLog,
                            String             serviceName,
                            OpenMetadataClient openMetadataClient)
    {
        super(localServerName, auditLog, serviceName,openMetadataClient, OpenMetadataType.DATA_FIELD.typeName);
    }



    /**
     * Create a new data field.
     *
     * @param userId                       userId of the user making the request.
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties                   properties for the new element.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createDataField(String                                userId,
                                  NewElementOptions                     newElementOptions,
                                  Map<String, ClassificationProperties> initialClassifications,
                                  DataFieldProperties                   properties,
                                  RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                             PropertyServerException,
                                                                                                             UserNotAuthorizedException
    {
        final String methodName = "createDataField";

        return super.createNewElement(userId,
                                      newElementOptions,
                                      initialClassifications,
                                      properties,
                                      parentRelationshipProperties,
                                      methodName);
    }


    /**
     * Create a new metadata element to represent a data field using an existing  element as a template.
     * The template defines additional classifications and relationships that should be added to the new data field.
     *
     * @param userId                       calling user
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the new metadata element
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public String createDataFieldFromTemplate(String                                userId,
                                              TemplateOptions                       templateOptions,
                                              String                                templateGUID,
                                              EntityProperties                      replacementProperties,
                                              Map<String, ClassificationProperties> replacementClassifications,
                                              Map<String, String>                   placeholderProperties,
                                              RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                         UserNotAuthorizedException,
                                                                                                                         PropertyServerException
    {
        return super.createElementFromTemplate(userId,
                                               templateOptions,
                                               templateGUID,
                                               replacementProperties,
                                               replacementClassifications,
                                               placeholderProperties,
                                               parentRelationshipProperties);
    }

    /**
     * Update the properties of a data field.
     *
     * @param userId                 userId of the user making the request.
     * @param dataFieldGUID          unique identifier of the data field (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties             properties for the element.
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateDataField(String              userId,
                                   String              dataFieldGUID,
                                   UpdateOptions       updateOptions,
                                   DataFieldProperties properties) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        final String methodName = "updateDataField";
        final String guidParameterName = "dataFieldGUID";

        return super.updateElement(userId,
                                   dataFieldGUID,
                                   guidParameterName,
                                   updateOptions,
                                   properties,
                                   methodName);
    }


    /**
     * Connect two data fields as parent and child.
     *
     * @param userId                 userId of the user making the request
     * @param parentDataFieldGUID    unique identifier of the parent data field
     * @param nestedDataFieldGUID    unique identifier of the child data field
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkNestedDataFields(String                    userId,
                                     String                    parentDataFieldGUID,
                                     String                    nestedDataFieldGUID,
                                     MakeAnchorOptions         makeAnchorOptions,
                                     NestedDataFieldProperties relationshipProperties) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName = "linkNestedDataFields";
        final String end1GUIDParameterName = "parentDataFieldGUID";
        final String end2GUIDParameterName = "nestedDataFieldGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(parentDataFieldGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(nestedDataFieldGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP.typeName,
                                                        parentDataFieldGUID,
                                                        nestedDataFieldGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach two data fields from one another.
     *
     * @param userId                 userId of the user making the request.
     * @param parentDataFieldGUID    unique identifier of the parent data field.
     * @param nestedDataFieldGUID    unique identifier of the child data field.
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachNestedDataFields(String        userId,
                                       String        parentDataFieldGUID,
                                       String        nestedDataFieldGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName = "detachNestedDataFields";
        final String end1GUIDParameterName = "parentDataFieldGUID";
        final String end2GUIDParameterName = "nestedDataFieldGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(parentDataFieldGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(nestedDataFieldGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP.typeName,
                                                        parentDataFieldGUID,
                                                        nestedDataFieldGUID,
                                                        deleteOptions);
    }


    /**
     * Delete a data field.
     *
     * @param userId                 userId of the user making the request.
     * @param dataFieldGUID          unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteDataField(String        userId,
                                String        dataFieldGUID,
                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        final String methodName = "deleteDataField";
        final String guidParameterName = "dataFieldGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldGUID, guidParameterName, methodName);

        openMetadataClient.deleteMetadataElementInStore(userId, dataFieldGUID, deleteOptions);
    }


    /**
     * Returns the list of data fields with a particular name.
     *
     * @param userId                 userId of the user making the request
     * @param name                   name of the element to return - match is full text match in qualifiedName or name
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDataFieldsByName(String       userId,
                                                             String       name,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName = "getDataFieldsByName";

        List<String> propertyNames = Arrays.asList(OpenMetadataProperty.QUALIFIED_NAME.name,
                                                   OpenMetadataProperty.IDENTIFIER.name,
                                                   OpenMetadataProperty.NAMESPACE_PATH.name,
                                                   OpenMetadataProperty.DISPLAY_NAME.name);

        return super.getRootElementsByName(userId, name, propertyNames, queryOptions, methodName);
    }


    /**
     * Return the properties of a specific data field.
     *
     * @param userId                 userId of the user making the request
     * @param dataFieldGUID          unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getDataFieldByGUID(String     userId,
                                                      String     dataFieldGUID,
                                                      GetOptions getOptions) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        final String methodName = "getDataFieldByGUID";
        final String guidParameterName = "dataFieldGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldGUID, guidParameterName, methodName);

        return super.getRootElementByGUID(userId, dataFieldGUID, getOptions, methodName);
    }


    /**
     * Retrieve the list of data fields metadata elements that contain the search string.
     *
     * @param userId                 calling user
     * @param searchString           string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findDataFields(String        userId,
                                                        String        searchString,
                                                        SearchOptions searchOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String methodName = "findDataFields";

        return super.findRootElements(userId, searchString, searchOptions, methodName);
    }


    /**
     * Attach a data field to another data field that it is linked to.
     *
     * @param userId                 userId of the user making the request
     * @param dataFieldOneGUID unique identifier of the data field that the link is from
     * @param dataFieldTwoGUID unique identifier of the data field that the link is to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkLinkedDataField(String                     userId,
                                    String                     dataFieldOneGUID,
                                    String                     dataFieldTwoGUID,
                                    MakeAnchorOptions          makeAnchorOptions,
                                    LinkedDataFieldProperties  relationshipProperties) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName            = "linkLinkedDataField";
        final String end1GUIDParameterName = "dataFieldOneGUID";
        final String end2GUIDParameterName = "dataFieldTwoGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldOneGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataFieldTwoGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.LINKED_DATA_FIELD_RELATIONSHIP.typeName,
                                                        dataFieldOneGUID,
                                                        dataFieldTwoGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data field from another data field that it was linked to.
     *
     * @param userId                 userId of the user making the request.
     * @param dataFieldOneGUID unique identifier of the data field that the link is from
     * @param dataFieldTwoGUID unique identifier of the data field that the link is to
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachLinkedDataField(String        userId,
                                      String        dataFieldOneGUID,
                                      String        dataFieldTwoGUID,
                                      DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        final String methodName            = "detachLinkedDataField";
        final String end1GUIDParameterName = "dataFieldOneGUID";
        final String end2GUIDParameterName = "dataFieldTwoGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldOneGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataFieldTwoGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.LINKED_DATA_FIELD_RELATIONSHIP.typeName,
                                                        dataFieldOneGUID,
                                                        dataFieldTwoGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a data field to the schema attribute that implements it.
     *
     * @param userId                 userId of the user making the request
     * @param dataFieldGUID unique identifier of the data field
     * @param schemaAttributeGUID unique identifier of the equivalent schema attribute
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSchemaAttributeDefinition(String                               userId,
                                              String                               dataFieldGUID,
                                              String                               schemaAttributeGUID,
                                              MakeAnchorOptions                    makeAnchorOptions,
                                              SchemaAttributeDefinitionProperties  relationshipProperties) throws InvalidParameterException,
                                                                                                                  PropertyServerException,
                                                                                                                  UserNotAuthorizedException
    {
        final String methodName            = "linkSchemaAttributeDefinition";
        final String end1GUIDParameterName = "dataFieldGUID";
        final String end2GUIDParameterName = "schemaAttributeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(schemaAttributeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SCHEMA_ATTRIBUTE_DEFINITION_RELATIONSHIP.typeName,
                                                        dataFieldGUID,
                                                        schemaAttributeGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data field from the schema attribute that implemented it.
     *
     * @param userId                 userId of the user making the request.
     * @param dataFieldGUID unique identifier of the data field
     * @param schemaAttributeGUID unique identifier of the equivalent schema attribute
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSchemaAttributeDefinition(String        userId,
                                                String        dataFieldGUID,
                                                String        schemaAttributeGUID,
                                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName            = "detachSchemaAttributeDefinition";
        final String end1GUIDParameterName = "dataFieldGUID";
        final String end2GUIDParameterName = "schemaAttributeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataFieldGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(schemaAttributeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SCHEMA_ATTRIBUTE_DEFINITION_RELATIONSHIP.typeName,
                                                        dataFieldGUID,
                                                        schemaAttributeGUID,
                                                        deleteOptions);
    }
}
