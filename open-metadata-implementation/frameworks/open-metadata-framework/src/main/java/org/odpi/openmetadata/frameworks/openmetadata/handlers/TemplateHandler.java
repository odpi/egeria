/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.handlers;


import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRootProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.SourcedFromProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.CatalogTemplateProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.TemplateProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.TemplateSubstituteProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;


import java.util.ArrayList;
import java.util.List;

/**
 * TemplateManager provides specialist methods for managing templates
 */
public class TemplateHandler extends OpenMetadataHandlerBase
{
    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param localServiceName       local service name
     * @param openMetadataClient     access to open metadata
     */
    public TemplateHandler(String             localServerName,
                           AuditLog           auditLog,
                           String             localServiceName,
                           OpenMetadataClient openMetadataClient)
    {
        super(localServerName,
              auditLog,
              localServiceName,
              openMetadataClient,
              OpenMetadataType.REFERENCEABLE.typeName);
    }
    

    /**
     * Classify an element as suitable to be used as a template for cataloguing elements of a similar types.
     *
     * @param userId        calling user
     * @param elementGUID   unique identifier of the element to classify as a template
     * @param properties    properties of the template
     * @throws InvalidParameterException  element not known, null userId or guid
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addTemplateClassification(String                 userId,
                                          String                 elementGUID,
                                          TemplateProperties     properties,
                                          MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        final String   methodName = "addTemplateClassification";
        final String   elementGUIDParameter = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameter, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the classification that indicates that this element can be used as a template.
     * Any specification is also removed.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void removeTemplateClassification(String                userId,
                                             String                elementGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        final String   methodName = "removeTemplateClassification";
        final String   elementGUIDParameter = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameter, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId, elementGUID, OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName, metadataSourceOptions);
    }



    /**
     * Classify an element as a template substitute.
     *
     * @param userId        calling user
     * @param elementGUID   unique identifier of the element to classify as a template
     * @param properties    properties of the template
     * @throws InvalidParameterException  element not known, null userId or guid
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addTemplateSubstituteClassification(String                       userId,
                                                    String                       elementGUID,
                                                    TemplateSubstituteProperties properties,
                                                    MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                                               UserNotAuthorizedException,
                                                                                                               PropertyServerException
    {
        final String   methodName = "addTemplateSubstituteClassification";
        final String   elementGUIDParameter = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameter, methodName);



        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.TEMPLATE_SUBSTITUTE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the TemplateSubstitute classification.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void removeTemplateSubstituteClassification(String                userId,
                                                       String                elementGUID,
                                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        final String   methodName = "removeTemplateSubstituteClassification";
        final String   elementGUIDParameter = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameter, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId, elementGUID, OpenMetadataType.TEMPLATE_SUBSTITUTE_CLASSIFICATION.typeName, metadataSourceOptions);
    }


    /**
     * Attach a template to an element that was created from it.
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID     unique identifier of the element
     * @param templateGUID      unique identifier of the template
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSourcedFrom(String                userId,
                                String                elementGUID,
                                String                templateGUID,
                                MakeAnchorOptions     makeAnchorOptions,
                                SourcedFromProperties relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkSourcedFrom";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "templateGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(templateGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SOURCED_FROM_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        templateGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a source template for an element.
     *
     * @param userId            userId of the user making the request
     * @param elementGUID     unique identifier of the element
     * @param templateGUID      unique identifier of the template
     * @param deleteOptions     options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSourcedFrom(String        userId,
                                  String        elementGUID,
                                  String        templateGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String methodName = "detachSourcedFrom";

        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "templateGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(templateGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SOURCED_FROM_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        templateGUID,
                                                        deleteOptions);
    }


    /**
     * Update an element using the properties and classifications of a template.  The template's placeholders are
     * replaced by the placeholderPropertyValues in the options, and the supplied properties (if any) take precedence
     * over the template's.  The element keeps its own qualified name unless the supplied properties include one.
     * Only the element itself is changed - elements anchored to the template (such as its connection) are not.
     *
     * @param userId                    userId of the user making the request
     * @param elementGUID               unique identifier of the element to update
     * @param templateGUID              unique identifier of the template
     * @param updateWithTemplateOptions options controlling the update, including the placeholder values
     * @param properties                optional properties that override the template's
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void updateElementFromTemplate(String                     userId,
                                          String                     elementGUID,
                                          String                     templateGUID,
                                          UpdateWithTemplateOptions  updateWithTemplateOptions,
                                          OpenMetadataRootProperties properties) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName                = "updateElementFromTemplate";
        final String elementGUIDParameterName  = "elementGUID";
        final String templateGUIDParameterName = "templateGUID";

        super.updateElementFromTemplate(userId,
                                        elementGUID,
                                        elementGUIDParameterName,
                                        templateGUID,
                                        templateGUIDParameterName,
                                        updateWithTemplateOptions,
                                        properties,
                                        methodName);
    }


    /**
     * Attach a template to an element that this template is relevant to.   For example, a project.
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID     unique identifier of the element
     * @param templateGUID      unique identifier of the template
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkCatalogTemplate(String                    userId,
                                    String                    elementGUID,
                                    String                    templateGUID,
                                    MakeAnchorOptions         makeAnchorOptions,
                                    CatalogTemplateProperties relationshipProperties) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        final String methodName            = "linkCatalogTemplate";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "templateGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(templateGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.CATALOG_TEMPLATE_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        templateGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a template for an element that this template is relevant to.   For example, a project.
     *
     * @param userId            userId of the user making the request.
     * @param elementGUID     unique identifier of the element
     * @param templateGUID      unique identifier of the template
     * @param deleteOptions     options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachCatalogTemplate(String        userId,
                                      String        elementGUID,
                                      String        templateGUID,
                                      DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        final String methodName = "detachCatalogTemplate";

        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "templateGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(templateGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.CATALOG_TEMPLATE_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        templateGUID,
                                                        deleteOptions);
    }


    /**
     * Return the templates with the requested name.
     *
     * @param userId        calling user
     * @param name          name to search for
     * @param queryOptions  options to control the query
     * @return list of templates
     * @throws InvalidParameterException  element not known, null userId or guid
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getTemplatesByName(String       userId,
                                                            String       name,
                                                            QueryOptions queryOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        final String methodName    = "getTemplatesByName";
        final String parameterName = "name";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validatePaging(queryOptions, openMetadataClient.getMaxPagingSize(), methodName);
        propertyHelper.validateMandatoryName(name, parameterName, methodName);

        List<OpenMetadataElement> openMetadataElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 this.getSearchClassifications(name, PropertyComparisonOperator.EQ),
                                                                                                 queryOptions);

        return super.convertRootElements(userId, openMetadataElements, queryOptions, methodName);
    }


    /**
     * Set up a search specification to locate elements with the Template classification whose displayName,
     * description or versionIdentifier matches the requested search value.
     * <br>
     * The properties searched are the ones on the <b>Template classification</b>, not on the entity carrying
     * it.  That distinction matters: a template's entity properties describe the element the template will
     * produce and are typically placeholders, so it is the classification that names the template.  The
     * classification declares displayName, description, versionIdentifier and additionalProperties - the
     * three string properties are the ones worth searching.
     *
     * @param searchValue value to search on
     * @param propertyComparisonOperator comparison operator to use
     * @return search specification
     */
    private SearchClassifications getSearchClassifications(String                     searchValue,
                                                           PropertyComparisonOperator propertyComparisonOperator)
    {
        PrimitiveTypePropertyValue requestedPropertyValue = new PrimitiveTypePropertyValue();

        requestedPropertyValue.setPrimitiveTypeCategory(PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_STRING);
        requestedPropertyValue.setPrimitiveValue(searchValue);
        requestedPropertyValue.setTypeName(PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_STRING.getDisplayName());

        List<PropertyCondition> conditions = new ArrayList<>();

        for (String propertyName : new String[]{OpenMetadataProperty.DISPLAY_NAME.name,
                                                 OpenMetadataProperty.DESCRIPTION.name,
                                                 OpenMetadataProperty.VERSION_IDENTIFIER.name})
        {
            PropertyCondition condition = new PropertyCondition();

            condition.setProperty(propertyName);
            condition.setOperator(propertyComparisonOperator);
            condition.setValue(requestedPropertyValue);

            conditions.add(condition);
        }

        SearchProperties searchClassificationProperties = new SearchProperties();

        searchClassificationProperties.setConditions(conditions);
        searchClassificationProperties.setMatchCriteria(MatchCriteria.ANY);

        SearchClassifications searchClassifications = new SearchClassifications();

        List<ClassificationCondition> classificationConditions = new ArrayList<>();
        ClassificationCondition       classificationCondition  = new ClassificationCondition();

        classificationCondition.setName(OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName);

        classificationCondition.setSearchProperties(searchClassificationProperties);
        classificationConditions.add(classificationCondition);

        searchClassifications.setConditions(classificationConditions);
        searchClassifications.setMatchCriteria(MatchCriteria.ALL);

        return searchClassifications;
    }
}
