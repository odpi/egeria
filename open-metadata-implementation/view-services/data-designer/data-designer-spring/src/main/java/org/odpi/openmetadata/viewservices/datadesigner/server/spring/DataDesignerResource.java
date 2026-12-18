/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservices.datadesigner.server.spring;

import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.odpi.openmetadata.commonservices.ffdc.rest.*;
import org.odpi.openmetadata.commonservices.ffdc.rest.GetRequestBody;
import org.odpi.openmetadata.viewservices.datadesigner.server.DataDesignerRESTServices;
import org.springframework.web.bind.annotation.*;


/**
 * The DataDesignerResource provides part of the server-side implementation of the Data Designer OMVS.
 */
@RestController
@RequestMapping("/servers/{serverName}/api/open-metadata/data-designer")
@SecurityScheme(
        name = "BearerAuthorization",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer",
        in = SecuritySchemeIn.HEADER
)
@Tag(name="API: Data Designer", description="Supports the building of data specifications and data dictionaries to support your teams when communicating data requirements to one another.  The data dictionary defines commonly used data fields, and the data specification defines the specific data requirements for a project. Data specifications are also used to describe the data provided by a digital product.",
        externalDocs=@ExternalDocumentation(description="Further Information",
                url="https://egeria-project.org/services/omvs/data-designer/overview/"))

public class DataDesignerResource
{
    private final DataDesignerRESTServices restAPI = new DataDesignerRESTServices();

    /**
     * Default constructor
     */
    public DataDesignerResource()
    {
    }


    /**
     * Create a data structure.
     *
     * @param serverName                 name of called server.
     * @param requestBody             properties for the data structure.
     *
     * @return unique identifier of the newly created element
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-structures")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataStructure",
            description="Create a data structure.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public GUIDResponse createDataStructure(@PathVariable
                                            String                               serverName,
                                            @RequestBody (required = false)
                                            NewElementRequestBody requestBody)
    {
        return restAPI.createDataStructure(serverName, requestBody);
    }


    /**
     * Create a new metadata element to represent a data structure using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName             calling user
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-structures/from-template")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataStructureFromTemplate",
            description="Create a new metadata element to represent a data structure using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public GUIDResponse createDataStructureFromTemplate(@PathVariable
                                                        String              serverName,
                                                        @RequestBody (required = false)
                                                        TemplateRequestBody requestBody)
    {
        return restAPI.createDataStructureFromTemplate(serverName, requestBody);
    }


    /**
     * Update the properties of a data structure.
     *
     * @param serverName         name of called server.
     * @param dataStructureGUID unique identifier of the data structure (returned from create)
     * @param requestBody     properties for the new element.
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-structures/{dataStructureGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updateDataStructure",
            description="Update the properties of a data structure.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public BooleanResponse updateDataStructure(@PathVariable
                                               String                                  serverName,
                                               @PathVariable
                                               String                                  dataStructureGUID,
                                               @RequestBody (required = false)
                                               UpdateElementRequestBody requestBody)
    {
        return restAPI.updateDataStructure(serverName, dataStructureGUID, requestBody);
    }


    /**
     * Attach a data field to a data structure.
     *
     * @param serverName         name of called server
     * @param dataStructureGUID  unique identifier of the first data structure
     * @param dataFieldGUID      unique identifier of the second data structure
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-structures/{dataStructureGUID}/member-data-fields/{dataFieldGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkMemberDataField",
            description="Attach a data field to a data structure.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public VoidResponse linkMemberDataField(@PathVariable
                                            String                  serverName,
                                            @PathVariable
                                            String                  dataStructureGUID,
                                            @PathVariable
                                            String                  dataFieldGUID,
                                            @RequestBody (required = false)
                                            NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkMemberDataField(serverName, dataStructureGUID, dataFieldGUID, requestBody);
    }


    /**
     * Detach a data field from a data structure.
     *
     * @param serverName         name of called server
     * @param parentDataStructureGUID  unique identifier of the first data structure
     * @param memberDataFieldGUID      unique identifier of the second data structure
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-structures/{parentDataStructureGUID}/member-data-fields/{memberDataFieldGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachMemberDataField",
            description="Detach a data field from a data structure.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public VoidResponse detachMemberDataField(@PathVariable
                                              String                    serverName,
                                              @PathVariable
                                              String parentDataStructureGUID,
                                              @PathVariable
                                              String memberDataFieldGUID,
                                              @RequestBody (required = false)
                                              DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachMemberDataField(serverName, parentDataStructureGUID, memberDataFieldGUID, requestBody);
    }


    /**
     * Delete a data structure.
     *
     * @param serverName         name of called server
     * @param dataStructureGUID  unique identifier of the element to delete
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-structures/{dataStructureGUID}/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteDataStructure",
            description="Delete a data structure.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public VoidResponse deleteDataStructure(@PathVariable
                                            String                    serverName,
                                            @PathVariable
                                            String                    dataStructureGUID,
                                            @RequestBody (required = false)
                                            DeleteElementRequestBody requestBody)
    {
        return restAPI.deleteDataStructure(serverName, dataStructureGUID, requestBody);
    }


    /**
     * Returns the list of data structures with a particular name.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-structures/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataStructuresByName",
            description="Returns the list of data structures with a particular name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public OpenMetadataRootElementsResponse getDataStructuresByName(@PathVariable
                                                                    String            serverName,
                                                                    @RequestBody (required = false)
                                                                    FilterRequestBody requestBody)
    {
        return restAPI.getDataStructuresByName(serverName, requestBody);
    }


    /**
     * Retrieve the list of data structure metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-structures/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findDataStructures",
            description="Retrieve the list of data structure metadata elements that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public OpenMetadataRootElementsResponse findDataStructures(@PathVariable
                                                               String                  serverName,
                                                               @RequestBody (required = false)
                                                               SearchStringRequestBody requestBody)
    {
        return restAPI.findDataStructures(serverName, requestBody);
    }


    /**
     * Return the properties of a specific data structure.
     *
     * @param serverName name of the service to route the request to
     * @param dataStructureGUID    unique identifier of the required element
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-structures/{dataStructureGUID}/retrieve")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataStructureByGUID",
            description="Return the properties of a specific data structure.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-structure"))

    public OpenMetadataRootElementResponse getDataStructureByGUID(@PathVariable
                                                                  String             serverName,
                                                                  @PathVariable
                                                                  String             dataStructureGUID,
                                                                  @RequestBody (required = false)
                                                                  GetRequestBody requestBody)
    {
        return restAPI.getDataStructureByGUID(serverName, dataStructureGUID, requestBody);
    }

    /*==============================================
     * Data Fields
     */

    /**
     * Create a data field.
     *
     * @param serverName                 name of called server.
     * @param requestBody             properties for the data field.
     *
     * @return unique identifier of the newly created element
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataField",
            description="Create a data field.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public GUIDResponse createDataField(@PathVariable
                                        String                               serverName,
                                        @RequestBody (required = false)
                                        NewElementRequestBody requestBody)
    {
        return restAPI.createDataField(serverName, requestBody);
    }


    /**
     * Create a new metadata element to represent a data field using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName             calling user
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/from-template")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataFieldFromTemplate",
            description="Create a new metadata element to represent a data field using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public GUIDResponse createDataFieldFromTemplate(@PathVariable
                                                    String              serverName,
                                                    @RequestBody (required = false)
                                                    TemplateRequestBody requestBody)
    {
        return restAPI.createDataFieldFromTemplate(serverName, requestBody);
    }


    /**
     * Update the properties of a data field.
     *
     * @param serverName         name of called server.
     * @param dataFieldGUID unique identifier of the data field (returned from create)
     * @param requestBody     properties for the new element.
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updateDataField",
            description="Update the properties of a data field.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public BooleanResponse updateDataField(@PathVariable
                                           String                                  serverName,
                                           @PathVariable
                                           String                                  dataFieldGUID,
                                           @RequestBody (required = false)
                                           UpdateElementRequestBody requestBody)
    {
        return restAPI.updateDataField(serverName, dataFieldGUID, requestBody);
    }


    /**
     * Connect two data field as parent and child.
     *
     * @param serverName         name of called server
     * @param parentDataFieldGUID  unique identifier of the parent data field
     * @param nestedDataFieldGUID      unique identifier of the child data field
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields/{parentDataFieldGUID}/nested-data-fields/{nestedDataFieldGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkNestedDataFields",
            description="Connect two data field as parent and child.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse linkNestedDataFields(@PathVariable
                                             String                   serverName,
                                             @PathVariable
                                             String                   parentDataFieldGUID,
                                             @PathVariable
                                             String nestedDataFieldGUID,
                                             @RequestBody (required = false)
                                             NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkNestedDataFields(serverName, parentDataFieldGUID, nestedDataFieldGUID, requestBody);
    }


    /**
     * Detach two data fields from one another.
     *
     * @param serverName         name of called server
     * @param parentDataFieldGUID  unique identifier of the parent data field
     * @param nestedDataFieldGUID      unique identifier of the child data field
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields/{parentDataFieldGUID}/nested-data-fields/{nestedDataFieldGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachNestedDataFields",
            description="Detach two data fields from one another.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse detachNestedDataFields(@PathVariable
                                               String                    serverName,
                                               @PathVariable
                                               String                    parentDataFieldGUID,
                                               @PathVariable
                                               String nestedDataFieldGUID,
                                               @RequestBody (required = false)
                                               DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachNestedDataFields(serverName, parentDataFieldGUID, nestedDataFieldGUID, requestBody);
    }


    /**
     * Delete a data field.
     *
     * @param serverName         name of called server
     * @param dataFieldGUID  unique identifier of the element to delete
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteDataField",
            description="Delete a data field.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse deleteDataField(@PathVariable
                                        String                    serverName,
                                        @PathVariable
                                        String                    dataFieldGUID,
                                        @RequestBody (required = false)
                                        DeleteElementRequestBody requestBody)
    {
        return restAPI.deleteDataField(serverName, dataFieldGUID, requestBody);
    }


    /**
     * Returns the list of data fields with a particular name.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataFieldsByName",
            description="Returns the list of data fields with a particular name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public OpenMetadataRootElementsResponse getDataFieldsByName(@PathVariable
                                                                String            serverName,
                                                                @RequestBody (required = false)
                                                                FilterRequestBody requestBody)
    {
        return restAPI.getDataFieldsByName(serverName, requestBody);
    }


    /**
     * Retrieve the list of data field metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findDataFields",
            description="Retrieve the list of data field metadata elements that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public OpenMetadataRootElementsResponse findDataFields(@PathVariable
                                                           String                  serverName,
                                                           @RequestBody (required = false)
                                                           SearchStringRequestBody requestBody)
    {
        return restAPI.findDataFields(serverName, requestBody);
    }


    /**
     * Return the properties of a specific data field.
     *
     * @param serverName name of the service to route the request to
     * @param dataFieldGUID    unique identifier of the required element
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/retrieve")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataFieldByGUID",
            description="Return the properties of a specific data field.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public OpenMetadataRootElementResponse getDataFieldByGUID(@PathVariable
                                                              String             serverName,
                                                              @PathVariable
                                                              String             dataFieldGUID,
                                                              @RequestBody (required = false)
                                                              GetRequestBody requestBody)
    {
        return restAPI.getDataFieldByGUID(serverName, dataFieldGUID, requestBody);
    }


    /*===============================================
     * Data value specifications (data classes and data grains)
     */

    /**
     * Create a data value specification.
     *
     * @param serverName                 name of called server.
     * @param requestBody             properties for the data value specification.
     *
     * @return unique identifier of the newly created element
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-value-specifications")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataValueSpecification",
            description="Create a data value specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public GUIDResponse createDataValueSpecification(@PathVariable
                                                     String                serverName,
                                                     @RequestBody (required = false)
                                                     NewElementRequestBody requestBody)
    {
        return restAPI.createDataValueSpecification(serverName, requestBody);
    }


    /**
     * Create a new metadata element to represent a data value specification using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName             calling user
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/from-template")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataValueSpecificationFromTemplate",
            description="Create a new metadata element to represent a data value specification using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public GUIDResponse createDataValueSpecificationFromTemplate(@PathVariable
                                                                 String              serverName,
                                                                 @RequestBody (required = false)
                                                                 TemplateRequestBody requestBody)
    {
        return restAPI.createDataValueSpecificationFromTemplate(serverName, requestBody);
    }


    /**
     * Update the properties of a data value specification.
     *
     * @param serverName         name of called server.
     * @param dataValueSpecificationGUID unique identifier of the data value specification (returned from create)
     * @param requestBody     properties for the new element.
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-value-specifications/{dataValueSpecificationGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updateDataValueSpecification",
            description="Update the properties of a data value specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public BooleanResponse updateDataValueSpecification(@PathVariable
                                                        String                                  serverName,
                                                        @PathVariable
                                                        String                                  dataValueSpecificationGUID,
                                                        @RequestBody (required = false)
                                                        UpdateElementRequestBody requestBody)
    {
        return restAPI.updateDataValueSpecification(serverName, dataValueSpecificationGUID, requestBody);
    }


    /**
     * Connect two data classes to show that one is used by the other when it is validating (typically a complex data item).
     *
     * @param serverName         name of called server
     * @param parentDataClassGUID  unique identifier of the parent data class
     * @param childDataClassGUID      unique identifier of the child data class
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-classes/{parentDataClassGUID}/nested-data-classes/{childDataClassGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkNestedDataClass",
            description="Connect two data classes to show that one is used by the other when it is validating (typically a complex data item).",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-class"))

    public VoidResponse linkNestedDataClass(@PathVariable
                                            String                                serverName,
                                            @PathVariable
                                            String                                parentDataClassGUID,
                                            @PathVariable
                                            String                                childDataClassGUID,
                                            @RequestBody (required = false)
                                                NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkNestedDataClass(serverName, parentDataClassGUID, childDataClassGUID, requestBody);
    }


    /**
     * Detach two nested data classes from one another.
     *
     * @param serverName         name of called server
     * @param parentDataClassGUID  unique identifier of the parent data class
     * @param childDataClassGUID      unique identifier of the child data class
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-classes/{parentDataClassGUID}/nested-data-classes/{childDataClassGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachNestedDataClass",
            description="Detach two nested data classes from one another.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-class"))

    public VoidResponse detachNestedDataClass(@PathVariable
                                              String                    serverName,
                                              @PathVariable
                                              String                    parentDataClassGUID,
                                              @PathVariable
                                              String                    childDataClassGUID,
                                              @RequestBody (required = false)
                                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachNestedDataClass(serverName, parentDataClassGUID, childDataClassGUID, requestBody);
    }


    /**
     * Connect two data value specifications to show that one provides a more specialist evaluation.
     *
     * @param serverName         name of called server
     * @param dataValueSpecificationGUID  unique identifier of the first data value specification
     * @param specializedDataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-value-specifications/{dataValueSpecificationGUID}/specialized-data-value-specifications/{specializedDataValueSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkSpecializedDataValueSpecification",
            description="Connect two data value specifications to show that one provides a more specialist evaluation.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public VoidResponse linkSpecializedDataValueSpecification(@PathVariable
                                                              String                  serverName,
                                                              @PathVariable
                                                              String dataValueSpecificationGUID,
                                                              @PathVariable
                                                              String specializedDataValueSpecificationGUID,
                                                              @RequestBody (required = false)
                                                              NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkSpecializedDataValueSpecification(serverName, dataValueSpecificationGUID, specializedDataValueSpecificationGUID, requestBody);
    }


    /**
     * Detach two data value specifications from one another.
     *
     * @param serverName         name of called server
     * @param dataValueSpecificationGUID  unique identifier of the first data value specification
     * @param specializedDataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-value-specifications/{dataValueSpecificationGUID}/specialized-data-value-specifications/{specializedDataValueSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachSpecializedDataValueSpecification",
            description="Detach two data value specifications from one another.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public VoidResponse detachSpecializedDataValueSpecification(@PathVariable
                                                                String                    serverName,
                                                                @PathVariable
                                                                String dataValueSpecificationGUID,
                                                                @PathVariable
                                                                String specializedDataValueSpecificationGUID,
                                                                @RequestBody (required = false)
                                                                DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachSpecializedDataValueSpecification(serverName, dataValueSpecificationGUID, specializedDataValueSpecificationGUID, requestBody);
    }


    /**
     * Connect an element to a data value specification that describes the data associated with this element.
     *
     * @param serverName         name of called server
     * @param elementGUID  unique identifier of the first data value specification
     * @param dataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/elements/{elementGUID}/data-value-specifications/{dataValueSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="assignDataValueSpecification",
            description="Connect an element to a data value specification that describes the data associated with this element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public VoidResponse assignDataValueSpecification(@PathVariable
                                                         String                  serverName,
                                                     @PathVariable String elementGUID,
                                                     @PathVariable
                                                         String dataValueSpecificationGUID,
                                                     @RequestBody (required = false)
                                                         NewRelationshipRequestBody requestBody)
    {
        return restAPI.assignDataValueSpecification(serverName, elementGUID, dataValueSpecificationGUID, requestBody);
    }


    /**
     * Detach an element from one of its assigned data value specifications.
     *
     * @param serverName         name of called server
     * @param elementGUID  unique identifier of the first data value specification
     * @param dataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/elements/{elementGUID}/data-value-specifications/{dataValueSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachDataValueSpecificationAssignment",
            description="Detach an element from one of its assigned data value specifications.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public VoidResponse detachDataValueSpecificationAssignment(@PathVariable
                                                                String                    serverName,
                                                                @PathVariable
                                                                String elementGUID,
                                                                @PathVariable
                                                                String dataValueSpecificationGUID,
                                                                @RequestBody (required = false)
                                                                DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachDataValueSpecificationAssignment(serverName, elementGUID, dataValueSpecificationGUID, requestBody);
    }


    /**
     * Delete a data value specification.
     *
     * @param serverName         name of called server
     * @param dataValueSpecificationGUID  unique identifier of the element to delete
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-value-specifications/{dataValueSpecificationGUID}/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteDataValueSpecification",
            description="Delete a data value specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public VoidResponse deleteDataValueSpecification(@PathVariable
                                                     String                    serverName,
                                                     @PathVariable
                                                     String                    dataValueSpecificationGUID,
                                                     @RequestBody (required = false)
                                                     DeleteElementRequestBody requestBody)
    {
        return restAPI.deleteDataValueSpecification(serverName, dataValueSpecificationGUID, requestBody);
    }


    /**
     * Returns the list of data value specifications with a particular name.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataValueSpecificationsByName",
            description="Returns the list of data value specifications with a particular name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public OpenMetadataRootElementsResponse getDataValueSpecificationsByName(@PathVariable
                                                                             String            serverName,
                                                                             @RequestBody (required = false)
                                                                             FilterRequestBody requestBody)
    {
        return restAPI.getDataValueSpecificationsByName(serverName, requestBody);
    }


    /**
     * Retrieve the list of data value specification metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findDataValueSpecifications",
            description="Retrieve the list of data value specification metadata elements that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public OpenMetadataRootElementsResponse findDataValueSpecifications(@PathVariable
                                                                        String                  serverName,
                                                                        @RequestBody (required = false)
                                                                        SearchStringRequestBody requestBody)
    {
        return restAPI.findDataValueSpecifications(serverName, requestBody);
    }


    /**
     * Return the properties of a specific data value specification.
     *
     * @param serverName name of the service to route the request to
     * @param dataValueSpecificationGUID    unique identifier of the required element
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/{dataValueSpecificationGUID}/retrieve")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataValueSpecificationByGUID",
            description="Return the properties of a specific data value specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-value-specification"))

    public OpenMetadataRootElementResponse getDataValueSpecificationByGUID(@PathVariable
                                                                           String             serverName,
                                                                           @PathVariable
                                                                           String             dataValueSpecificationGUID,
                                                                           @RequestBody (required = false)
                                                                           GetRequestBody requestBody)
    {
        return restAPI.getDataValueSpecificationByGUID(serverName, dataValueSpecificationGUID, requestBody);
    }


    /*
     * Assembling a data specification
     */


    /**
     * Connect an element that is part of a data design to a data value specification to show that the data value specification should be used
     * as the specification for the data values when interpreting the data definition.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param dataValueSpecificationGUID          unique identifier of the data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-definitions/{dataDefinitionGUID}/data-value-specification-definition/{dataValueSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkDataValueSpecificationDefinition",
            description="Connect an element that is part of a data design to a data value specification to show that the data value specification should be used as the specification for the data values when interpreting the data definition.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-specification"))

    public VoidResponse linkDataValueSpecificationDefinition(@PathVariable String                    serverName,
                                                             @PathVariable String                    dataDefinitionGUID,
                                                             @PathVariable String dataValueSpecificationGUID,
                                                             @RequestBody (required = false)
                                                             NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkDataValueSpecificationDefinition(serverName, dataDefinitionGUID, dataValueSpecificationGUID, requestBody);
    }


    /**
     * Detach a data definition from a data value specification.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param dataValueSpecificationGUID          unique identifier of the data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-definitions/{dataDefinitionGUID}/data-value-specification-definition/{dataValueSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachDataValueSpecificationDefinition",
            description="Detach a data definition from a data value specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-specification"))

    public VoidResponse detachDataValueSpecificationDefinition(@PathVariable String                    serverName,
                                                               @PathVariable String                    dataDefinitionGUID,
                                                               @PathVariable String dataValueSpecificationGUID,
                                                               @RequestBody (required = false)
                                                               DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachDataValueSpecificationDefinition(serverName, dataDefinitionGUID, dataValueSpecificationGUID, requestBody);
    }


    /**
     * Connect an element that is part of a data design to a glossary term to show that the term should be used
     * as the semantic definition for the data values when interpreting the data definition.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param glossaryTermGUID       unique identifier of the glossary term
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-definitions/{dataDefinitionGUID}/semantic-definition/{glossaryTermGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkSemanticDefinition",
            description="Connect an element that is part of a data design to a glossary term to show that the term should be used as the semantic definition for the data values when interpreting the data definition.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-specification"))

    public VoidResponse linkSemanticDefinition(@PathVariable String                    serverName,
                                               @PathVariable String                    dataDefinitionGUID,
                                               @PathVariable String                    glossaryTermGUID,
                                               @RequestBody (required = false)
                                               NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkSemanticDefinition(serverName, dataDefinitionGUID, glossaryTermGUID, requestBody);
    }


    /**
     * Detach a data definition from a glossary term.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param glossaryTermGUID       unique identifier of the glossary term
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-definitions/{dataDefinitionGUID}/semantic-definition/{glossaryTermGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachSemanticDefinition",
            description="Detach a data definition from a glossary term.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-specification"))

    public VoidResponse detachSemanticDefinition(@PathVariable String                    serverName,
                                                 @PathVariable String                    dataDefinitionGUID,
                                                 @PathVariable String                    glossaryTermGUID,
                                                 @RequestBody (required = false)
                                                 DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachSemanticDefinition(serverName, dataDefinitionGUID, glossaryTermGUID, requestBody);
    }

    /**
     * Connect a certification type to a data structure to guide the survey action service (that checks the data
     * quality of a data resource as part of certifying it with the supplied certification type) to the definition
     * of the data structure to use as a specification of how the data should be both structured and (if
     * data value specifications are attached to the associated data fields using the DataValueSpecificationDefinition relationship)
     * contain the valid values.
     *
     * @param serverName         name of called server
     * @param certificationTypeGUID  unique identifier of the certification type
     * @param dataStructureGUID      unique identifier of the data structure
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/certification-types/{certificationTypeGUID}/data-structure-definition/{dataStructureGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkCertificationTypeToDataStructure",
            description="Connect a certification type to a data structure to guide the survey action service (that checks the data quality of a data resource as part of certifying it with the supplied certification type) to the definition of the data structure to use as a specification of how the data should be both structured and (if data value specifications are attached to the associated data fields using the DataValueSpecificationDefinition relationship) contain the valid values.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-specification"))

    public VoidResponse linkCertificationTypeToDataStructure(@PathVariable String                    serverName,
                                                             @PathVariable String                    certificationTypeGUID,
                                                             @PathVariable String                    dataStructureGUID,
                                                             @RequestBody (required = false)
                                                             NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkCertificationTypeToDataStructure(serverName, certificationTypeGUID, dataStructureGUID, requestBody);
    }


    /**
     * Detach a data structure from a certification type.
     *
     * @param serverName         name of called server
     * @param certificationTypeGUID  unique identifier of the certification type
     * @param dataStructureGUID      unique identifier of the data structure
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/certification-types/{certificationTypeGUID}/data-structure-definition/{dataStructureGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachCertificationTypeToDataStructure",
            description="Detach a data structure from a certification type.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-specification"))
    public VoidResponse detachCertificationTypeToDataStructure(@PathVariable String                    serverName,
                                                               @PathVariable String                    certificationTypeGUID,
                                                               @PathVariable String                    dataStructureGUID,
                                                               @RequestBody (required = false)
                                                               DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachCertificationTypeToDataStructure(serverName, certificationTypeGUID, dataStructureGUID, requestBody);
    }

    /**
     * Attach a data field to another data field that it is linked to.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldOneGUID unique identifier of the data field that the link is from
     * @param dataFieldTwoGUID unique identifier of the data field that the link is to
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/{dataFieldOneGUID}/linked-data-fields/{dataFieldTwoGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkLinkedDataField",
            description="Attach a data field to another data field that it is linked to.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse linkLinkedDataField(@PathVariable String serverName,
                                            @PathVariable String dataFieldOneGUID,
                                            @PathVariable String dataFieldTwoGUID,
                                            @RequestBody (required = false)
                                            NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkLinkedDataField(serverName, dataFieldOneGUID, dataFieldTwoGUID, requestBody);
    }


    /**
     * Detach a data field from another data field that it was linked to.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldOneGUID unique identifier of the data field that the link is from
     * @param dataFieldTwoGUID unique identifier of the data field that the link is to
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/{dataFieldOneGUID}/linked-data-fields/{dataFieldTwoGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachLinkedDataField",
            description="Detach a data field from another data field that it was linked to.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse detachLinkedDataField(@PathVariable String serverName,
                                              @PathVariable String dataFieldOneGUID,
                                              @PathVariable String dataFieldTwoGUID,
                                              @RequestBody (required = false)
                                              DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachLinkedDataField(serverName, dataFieldOneGUID, dataFieldTwoGUID, requestBody);
    }


    /**
     * Attach a data field to the schema attribute that implements it.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldGUID unique identifier of the data field
     * @param schemaAttributeGUID unique identifier of the equivalent schema attribute
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/schema-attribute-definitions/{schemaAttributeGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkSchemaAttributeDefinition",
            description="Attach a data field to the schema attribute that implements it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse linkSchemaAttributeDefinition(@PathVariable String serverName,
                                                      @PathVariable String dataFieldGUID,
                                                      @PathVariable String schemaAttributeGUID,
                                                      @RequestBody (required = false)
                                                      NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkSchemaAttributeDefinition(serverName, dataFieldGUID, schemaAttributeGUID, requestBody);
    }


    /**
     * Detach a data field from the schema attribute that implemented it.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldGUID unique identifier of the data field
     * @param schemaAttributeGUID unique identifier of the equivalent schema attribute
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/schema-attribute-definitions/{schemaAttributeGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachSchemaAttributeDefinition",
            description="Detach a data field from the schema attribute that implemented it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse detachSchemaAttributeDefinition(@PathVariable String serverName,
                                                        @PathVariable String dataFieldGUID,
                                                        @PathVariable String schemaAttributeGUID,
                                                        @RequestBody (required = false)
                                                        DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachSchemaAttributeDefinition(serverName, dataFieldGUID, schemaAttributeGUID, requestBody);
    }


    /**
     * Attach a data structure to the schema type that implements it.
     *
     * @param serverName name of the server to route the request to
     * @param dataStructureGUID unique identifier of the data structure
     * @param schemaTypeGUID unique identifier of the equivalent schema type
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-structures/{dataStructureGUID}/schema-type-definitions/{schemaTypeGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkSchemaTypeDefinition",
            description="Attach a data structure to the schema type that implements it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse linkSchemaTypeDefinition(@PathVariable String serverName,
                                                 @PathVariable String dataStructureGUID,
                                                 @PathVariable String schemaTypeGUID,
                                                 @RequestBody (required = false)
                                                 NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkSchemaTypeDefinition(serverName, dataStructureGUID, schemaTypeGUID, requestBody);
    }


    /**
     * Detach a data structure from the schema type that implemented it.
     *
     * @param serverName name of the server to route the request to
     * @param dataStructureGUID unique identifier of the data structure
     * @param schemaTypeGUID unique identifier of the equivalent schema type
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-structures/{dataStructureGUID}/schema-type-definitions/{schemaTypeGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachSchemaTypeDefinition",
            description="Detach a data structure from the schema type that implemented it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/data-field"))

    public VoidResponse detachSchemaTypeDefinition(@PathVariable String serverName,
                                                   @PathVariable String dataStructureGUID,
                                                   @PathVariable String schemaTypeGUID,
                                                   @RequestBody (required = false)
                                                   DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachSchemaTypeDefinition(serverName, dataStructureGUID, schemaTypeGUID, requestBody);
    }


    /**
     * Attach a measurement specification to the data field that describes the basis for the measurement - for example, the denominator for a percentage.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/{measurementSpecificationGUID}/basis-data-fields/{dataFieldGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkBasisDataField",
            description="Attach a measurement specification to the data field that describes the basis for the measurement - for example, the denominator for a percentage.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0582-Report-Specifications/"))

    public VoidResponse linkBasisDataField(@PathVariable String serverName,
                                  @PathVariable String measurementSpecificationGUID,
                                  @PathVariable String dataFieldGUID,
                                  @RequestBody (required = false)
                                  NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkBasisDataField(serverName, measurementSpecificationGUID, dataFieldGUID, requestBody);
    }


    /**
     * Detach a measurement specification from the data field that describes the basis for the measurement.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/{measurementSpecificationGUID}/basis-data-fields/{dataFieldGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachBasisDataField",
            description="Detach a measurement specification from the data field that describes the basis for the measurement.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0582-Report-Specifications/"))

    public VoidResponse detachBasisDataField(@PathVariable String serverName,
                                  @PathVariable String measurementSpecificationGUID,
                                  @PathVariable String dataFieldGUID,
                                  @RequestBody (required = false)
                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachBasisDataField(serverName, measurementSpecificationGUID, dataFieldGUID, requestBody);
    }


    /**
     * Attach a measurement specification to the data field that describes the time of the measurement.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/{measurementSpecificationGUID}/as-of-data-fields/{dataFieldGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkAsOfDataField",
            description="Attach a measurement specification to the data field that describes the time of the measurement.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0582-Report-Specifications/"))

    public VoidResponse linkAsOfDataField(@PathVariable String serverName,
                                  @PathVariable String measurementSpecificationGUID,
                                  @PathVariable String dataFieldGUID,
                                  @RequestBody (required = false)
                                  NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkAsOfDataField(serverName, measurementSpecificationGUID, dataFieldGUID, requestBody);
    }


    /**
     * Detach a measurement specification from the data field that describes the time of the measurement.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/data-value-specifications/{measurementSpecificationGUID}/as-of-data-fields/{dataFieldGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachAsOfDataField",
            description="Detach a measurement specification from the data field that describes the time of the measurement.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0582-Report-Specifications/"))

    public VoidResponse detachAsOfDataField(@PathVariable String serverName,
                                  @PathVariable String measurementSpecificationGUID,
                                  @PathVariable String dataFieldGUID,
                                  @RequestBody (required = false)
                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachAsOfDataField(serverName, measurementSpecificationGUID, dataFieldGUID, requestBody);
    }


    /**
     * Attach a report type to a report that was generated using this type.
     *
     * @param serverName name of the server to route the request to
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/report-types/{reportTypeGUID}/report-type-instances/{reportGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkReportTypeInstance",
            description="Attach a report type to a report that was generated using this type.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0582-Report-Specifications/"))

    public VoidResponse linkReportTypeInstance(@PathVariable String serverName,
                                  @PathVariable String reportTypeGUID,
                                  @PathVariable String reportGUID,
                                  @RequestBody (required = false)
                                  NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkReportTypeInstance(serverName, reportTypeGUID, reportGUID, requestBody);
    }


    /**
     * Detach a report type from a report that was generated using this type.
     *
     * @param serverName name of the server to route the request to
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/report-types/{reportTypeGUID}/report-type-instances/{reportGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachReportTypeInstance",
            description="Detach a report type from a report that was generated using this type.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0582-Report-Specifications/"))

    public VoidResponse detachReportTypeInstance(@PathVariable String serverName,
                                  @PathVariable String reportTypeGUID,
                                  @PathVariable String reportGUID,
                                  @RequestBody (required = false)
                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachReportTypeInstance(serverName, reportTypeGUID, reportGUID, requestBody);
    }


    /**
     * Attach a results set to a report that was generated from it.
     *
     * @param serverName name of the server to route the request to
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/results-sets/{resultsSetGUID}/report-runs/{reportGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkReportRunOf",
            description="Attach a results set to a report that was generated from it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/7/0725-Smart-Collections/"))

    public VoidResponse linkReportRunOf(@PathVariable String serverName,
                                  @PathVariable String resultsSetGUID,
                                  @PathVariable String reportGUID,
                                  @RequestBody (required = false)
                                  NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkReportRunOf(serverName, resultsSetGUID, reportGUID, requestBody);
    }


    /**
     * Detach a results set from a report that was generated from it.
     *
     * @param serverName name of the server to route the request to
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/results-sets/{resultsSetGUID}/report-runs/{reportGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachReportRunOf",
            description="Detach a results set from a report that was generated from it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/7/0725-Smart-Collections/"))

    public VoidResponse detachReportRunOf(@PathVariable String serverName,
                                  @PathVariable String resultsSetGUID,
                                  @PathVariable String reportGUID,
                                  @RequestBody (required = false)
                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachReportRunOf(serverName, resultsSetGUID, reportGUID, requestBody);
    }


    /*==============================================
     * Folder Layouts
     */

    /**
     * Create a data folder layout specification.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties for the data folder layout specification
     *
     * @return unique identifier of the newly created element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataFolderLayoutSpecification",
            description="Create a data folder layout specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public GUIDResponse createDataFolderLayoutSpecification(@PathVariable String serverName,
                                                            @RequestBody (required = false)
                                                            NewElementRequestBody requestBody)
    {
        return restAPI.createDataFolderLayoutSpecification(serverName, requestBody);
    }


    /**
     * Create a new metadata element to represent a data folder layout specification using an existing metadata element as a template.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/from-template")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createDataFolderLayoutSpecificationFromTemplate",
            description="Create a new metadata element to represent a data folder layout specification using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public GUIDResponse createDataFolderLayoutSpecificationFromTemplate(@PathVariable String serverName,
                                                                        @RequestBody (required = false)
                                                                        TemplateRequestBody requestBody)
    {
        return restAPI.createDataFolderLayoutSpecificationFromTemplate(serverName, requestBody);
    }


    /**
     * Update the properties of a data folder layout specification.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification (returned from create)
     * @param requestBody properties for the element
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updateDataFolderLayoutSpecification",
            description="Update the properties of a data folder layout specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public BooleanResponse updateDataFolderLayoutSpecification(@PathVariable String serverName,
                                                               @PathVariable String dataFolderLayoutSpecificationGUID,
                                                               @RequestBody (required = false)
                                                               UpdateElementRequestBody requestBody)
    {
        return restAPI.updateDataFolderLayoutSpecification(serverName, dataFolderLayoutSpecificationGUID, requestBody);
    }


    /**
     * Delete a data folder layout specification.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the element to delete
     * @param requestBody options for the delete
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteDataFolderLayoutSpecification",
            description="Delete a data folder layout specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse deleteDataFolderLayoutSpecification(@PathVariable String serverName,
                                                            @PathVariable String dataFolderLayoutSpecificationGUID,
                                                            @RequestBody (required = false)
                                                            DeleteElementRequestBody requestBody)
    {
        return restAPI.deleteDataFolderLayoutSpecification(serverName, dataFolderLayoutSpecificationGUID, requestBody);
    }


    /**
     * Returns the list of data folder layout specifications with a particular name.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody name to search for
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataFolderLayoutSpecificationsByName",
            description="Returns the list of data folder layout specifications with a particular name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public OpenMetadataRootElementsResponse getDataFolderLayoutSpecificationsByName(@PathVariable String serverName,
                                                                                    @RequestBody (required = false)
                                                                                    FilterRequestBody requestBody)
    {
        return restAPI.getDataFolderLayoutSpecificationsByName(serverName, requestBody);
    }


    /**
     * Retrieve the list of data folder layout specifications that contain the search string.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findDataFolderLayoutSpecifications",
            description="Retrieve the list of data folder layout specifications that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public OpenMetadataRootElementsResponse findDataFolderLayoutSpecifications(@PathVariable String serverName,
                                                                               @RequestBody (required = false)
                                                                               SearchStringRequestBody requestBody)
    {
        return restAPI.findDataFolderLayoutSpecifications(serverName, requestBody);
    }


    /**
     * Return the properties of a specific data folder layout specification.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the required element
     * @param requestBody options for the retrieve
     *
     * @return requested metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/retrieve")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getDataFolderLayoutSpecificationByGUID",
            description="Return the properties of a specific data folder layout specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public OpenMetadataRootElementResponse getDataFolderLayoutSpecificationByGUID(@PathVariable String serverName,
                                                                                  @PathVariable String dataFolderLayoutSpecificationGUID,
                                                                                  @RequestBody (required = false)
                                                                                  GetRequestBody requestBody)
    {
        return restAPI.getDataFolderLayoutSpecificationByGUID(serverName, dataFolderLayoutSpecificationGUID, requestBody);
    }


    /**
     * Create a path segment specification.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties for the path segment specification
     *
     * @return unique identifier of the newly created element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createPathSegmentSpecification",
            description="Create a path segment specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public GUIDResponse createPathSegmentSpecification(@PathVariable String serverName,
                                                       @RequestBody (required = false)
                                                       NewElementRequestBody requestBody)
    {
        return restAPI.createPathSegmentSpecification(serverName, requestBody);
    }


    /**
     * Create a new metadata element to represent a path segment specification using an existing metadata element as a template.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/from-template")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createPathSegmentSpecificationFromTemplate",
            description="Create a new metadata element to represent a path segment specification using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public GUIDResponse createPathSegmentSpecificationFromTemplate(@PathVariable String serverName,
                                                                   @RequestBody (required = false)
                                                                   TemplateRequestBody requestBody)
    {
        return restAPI.createPathSegmentSpecificationFromTemplate(serverName, requestBody);
    }


    /**
     * Update the properties of a path segment specification.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification (returned from create)
     * @param requestBody properties for the element
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updatePathSegmentSpecification",
            description="Update the properties of a path segment specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public BooleanResponse updatePathSegmentSpecification(@PathVariable String serverName,
                                                          @PathVariable String pathSegmentSpecificationGUID,
                                                          @RequestBody (required = false)
                                                          UpdateElementRequestBody requestBody)
    {
        return restAPI.updatePathSegmentSpecification(serverName, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Delete a path segment specification.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the element to delete
     * @param requestBody options for the delete
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deletePathSegmentSpecification",
            description="Delete a path segment specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse deletePathSegmentSpecification(@PathVariable String serverName,
                                                       @PathVariable String pathSegmentSpecificationGUID,
                                                       @RequestBody (required = false)
                                                       DeleteElementRequestBody requestBody)
    {
        return restAPI.deletePathSegmentSpecification(serverName, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Returns the list of path segment specifications with a particular name.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody name to search for
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getPathSegmentSpecificationsByName",
            description="Returns the list of path segment specifications with a particular name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public OpenMetadataRootElementsResponse getPathSegmentSpecificationsByName(@PathVariable String serverName,
                                                                               @RequestBody (required = false)
                                                                               FilterRequestBody requestBody)
    {
        return restAPI.getPathSegmentSpecificationsByName(serverName, requestBody);
    }


    /**
     * Retrieve the list of path segment specifications that contain the search string.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findPathSegmentSpecifications",
            description="Retrieve the list of path segment specifications that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public OpenMetadataRootElementsResponse findPathSegmentSpecifications(@PathVariable String serverName,
                                                                          @RequestBody (required = false)
                                                                          SearchStringRequestBody requestBody)
    {
        return restAPI.findPathSegmentSpecifications(serverName, requestBody);
    }


    /**
     * Return the properties of a specific path segment specification.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the required element
     * @param requestBody options for the retrieve
     *
     * @return requested metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/retrieve")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getPathSegmentSpecificationByGUID",
            description="Return the properties of a specific path segment specification.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public OpenMetadataRootElementResponse getPathSegmentSpecificationByGUID(@PathVariable String serverName,
                                                                             @PathVariable String pathSegmentSpecificationGUID,
                                                                             @RequestBody (required = false)
                                                                             GetRequestBody requestBody)
    {
        return restAPI.getPathSegmentSpecificationByGUID(serverName, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Attach a data folder layout specification to a path segment specification that it declares.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/path-grammar/{pathSegmentSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkPathGrammar",
            description="Attach a data folder layout specification to a path segment specification that it declares.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkPathGrammar(@PathVariable String serverName,
                                        @PathVariable String dataFolderLayoutSpecificationGUID,
                                        @PathVariable String pathSegmentSpecificationGUID,
                                        @RequestBody (required = false)
                                        NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkPathGrammar(serverName, dataFolderLayoutSpecificationGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Detach a data folder layout specification from a path segment specification that it declares.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/path-grammar/{pathSegmentSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachPathGrammar",
            description="Detach a data folder layout specification from a path segment specification that it declares.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachPathGrammar(@PathVariable String serverName,
                                          @PathVariable String dataFolderLayoutSpecificationGUID,
                                          @PathVariable String pathSegmentSpecificationGUID,
                                          @RequestBody (required = false)
                                          DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachPathGrammar(serverName, dataFolderLayoutSpecificationGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
     *
     * @param serverName name of the server to route the request to
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layouts/folders/{folderGUID}/allowed-path-segments/{pathSegmentSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkAllowedPathSegment",
            description="Attach a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkAllowedPathSegment(@PathVariable String serverName,
                                               @PathVariable String folderGUID,
                                               @PathVariable String pathSegmentSpecificationGUID,
                                               @RequestBody (required = false)
                                               NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkAllowedPathSegment(serverName, folderGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is allowed directly inside it.
     *
     * @param serverName name of the server to route the request to
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layouts/folders/{folderGUID}/allowed-path-segments/{pathSegmentSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachAllowedPathSegment",
            description="Detach a folder in a data folder layout from a path segment specification that is allowed directly inside it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachAllowedPathSegment(@PathVariable String serverName,
                                                 @PathVariable String folderGUID,
                                                 @PathVariable String pathSegmentSpecificationGUID,
                                                 @RequestBody (required = false)
                                                 DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachAllowedPathSegment(serverName, folderGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
     *
     * @param serverName name of the server to route the request to
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layouts/folders/{folderGUID}/required-path-segments/{pathSegmentSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkRequiredPathSegment",
            description="Attach a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkRequiredPathSegment(@PathVariable String serverName,
                                                @PathVariable String folderGUID,
                                                @PathVariable String pathSegmentSpecificationGUID,
                                                @RequestBody (required = false)
                                                NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkRequiredPathSegment(serverName, folderGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is required directly inside it.
     *
     * @param serverName name of the server to route the request to
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layouts/folders/{folderGUID}/required-path-segments/{pathSegmentSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachRequiredPathSegment",
            description="Detach a folder in a data folder layout from a path segment specification that is required directly inside it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachRequiredPathSegment(@PathVariable String serverName,
                                                  @PathVariable String folderGUID,
                                                  @PathVariable String pathSegmentSpecificationGUID,
                                                  @RequestBody (required = false)
                                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachRequiredPathSegment(serverName, folderGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.
     *
     * @param serverName name of the server to route the request to
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layouts/folders/{folderGUID}/unchecked-path-segments/{pathSegmentSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkUncheckedPathSegment",
            description="Attach a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkUncheckedPathSegment(@PathVariable String serverName,
                                                 @PathVariable String folderGUID,
                                                 @PathVariable String pathSegmentSpecificationGUID,
                                                 @RequestBody (required = false)
                                                 NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkUncheckedPathSegment(serverName, folderGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is not checked inside it.
     *
     * @param serverName name of the server to route the request to
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layouts/folders/{folderGUID}/unchecked-path-segments/{pathSegmentSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachUncheckedPathSegment",
            description="Detach a folder in a data folder layout from a path segment specification that is not checked inside it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachUncheckedPathSegment(@PathVariable String serverName,
                                                   @PathVariable String folderGUID,
                                                   @PathVariable String pathSegmentSpecificationGUID,
                                                   @RequestBody (required = false)
                                                   DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachUncheckedPathSegment(serverName, folderGUID, pathSegmentSpecificationGUID, requestBody);
    }


    /**
     * Attach a path segment specification to the data field that describes one of the tokens in its name pattern.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/path-segment-tokens/{dataFieldGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkPathSegmentToken",
            description="Attach a path segment specification to the data field that describes one of the tokens in its name pattern.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkPathSegmentToken(@PathVariable String serverName,
                                             @PathVariable String pathSegmentSpecificationGUID,
                                             @PathVariable String dataFieldGUID,
                                             @RequestBody (required = false)
                                             NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkPathSegmentToken(serverName, pathSegmentSpecificationGUID, dataFieldGUID, requestBody);
    }


    /**
     * Detach a path segment specification from a data field that describes one of the tokens in its name pattern.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/path-segment-tokens/{dataFieldGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachPathSegmentToken",
            description="Detach a path segment specification from a data field that describes one of the tokens in its name pattern.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachPathSegmentToken(@PathVariable String serverName,
                                               @PathVariable String pathSegmentSpecificationGUID,
                                               @PathVariable String dataFieldGUID,
                                               @RequestBody (required = false)
                                               DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachPathSegmentToken(serverName, pathSegmentSpecificationGUID, dataFieldGUID, requestBody);
    }


    /**
     * Attach a path segment specification for a file to the data structure that describes the fields that the content of the file must have.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/path-segment-contents/{dataStructureGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkPathSegmentContent",
            description="Attach a path segment specification for a file to the data structure that describes the fields that the content of the file must have.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkPathSegmentContent(@PathVariable String serverName,
                                             @PathVariable String pathSegmentSpecificationGUID,
                                             @PathVariable String dataStructureGUID,
                                             @RequestBody (required = false)
                                             NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkPathSegmentContent(serverName, pathSegmentSpecificationGUID, dataStructureGUID, requestBody);
    }


    /**
     * Detach a path segment specification for a file from a data structure that describes the fields that the content of the file must have.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/path-segment-contents/{dataStructureGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachPathSegmentContent",
            description="Detach a path segment specification for a file from a data structure that describes the fields that the content of the file must have.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachPathSegmentContent(@PathVariable String serverName,
                                               @PathVariable String pathSegmentSpecificationGUID,
                                               @PathVariable String dataStructureGUID,
                                               @RequestBody (required = false)
                                               DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachPathSegmentContent(serverName, pathSegmentSpecificationGUID, dataStructureGUID, requestBody);
    }


    /**
     * Attach a data field to a data value that is a value of the data field.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/data-field-values/{dataValueGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkDataFieldValue",
            description="Attach a data field to a data value that is a value of the data field.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkDataFieldValue(@PathVariable String serverName,
                                           @PathVariable String dataFieldGUID,
                                           @PathVariable String dataValueGUID,
                                           @RequestBody (required = false)
                                           NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkDataFieldValue(serverName, dataFieldGUID, dataValueGUID, requestBody);
    }


    /**
     * Detach a data field from a data value that is a value of the data field.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-fields/{dataFieldGUID}/data-field-values/{dataValueGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachDataFieldValue",
            description="Detach a data field from a data value that is a value of the data field.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachDataFieldValue(@PathVariable String serverName,
                                             @PathVariable String dataFieldGUID,
                                             @PathVariable String dataValueGUID,
                                             @RequestBody (required = false)
                                             DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachDataFieldValue(serverName, dataFieldGUID, dataValueGUID, requestBody);
    }


    /**
     * Attach a data folder layout specification to a data folder layout specification that it extends.
     *
     * @param serverName name of the server to route the request to
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{extensionSpecificationGUID}/extended-data-folder-layouts/{baseSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkDataFolderLayoutExtension",
            description="Attach a data folder layout specification to a data folder layout specification that it extends.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkDataFolderLayoutExtension(@PathVariable String serverName,
                                                      @PathVariable String extensionSpecificationGUID,
                                                      @PathVariable String baseSpecificationGUID,
                                                      @RequestBody (required = false)
                                                      NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkDataFolderLayoutExtension(serverName, extensionSpecificationGUID, baseSpecificationGUID, requestBody);
    }


    /**
     * Detach a data folder layout specification from a data folder layout specification that it extends.
     *
     * @param serverName name of the server to route the request to
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{extensionSpecificationGUID}/extended-data-folder-layouts/{baseSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachDataFolderLayoutExtension",
            description="Detach a data folder layout specification from a data folder layout specification that it extends.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachDataFolderLayoutExtension(@PathVariable String serverName,
                                                        @PathVariable String extensionSpecificationGUID,
                                                        @PathVariable String baseSpecificationGUID,
                                                        @RequestBody (required = false)
                                                        DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachDataFolderLayoutExtension(serverName, extensionSpecificationGUID, baseSpecificationGUID, requestBody);
    }


    /**
     * Attach a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.
     *
     * @param serverName name of the server to route the request to
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/governance-definitions/{governanceDefinitionGUID}/data-folder-layout-definitions/{dataFolderLayoutSpecificationGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkDataFolderLayoutDefinition",
            description="Attach a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkDataFolderLayoutDefinition(@PathVariable String serverName,
                                                       @PathVariable String governanceDefinitionGUID,
                                                       @PathVariable String dataFolderLayoutSpecificationGUID,
                                                       @RequestBody (required = false)
                                                       NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkDataFolderLayoutDefinition(serverName, governanceDefinitionGUID, dataFolderLayoutSpecificationGUID, requestBody);
    }


    /**
     * Detach a governance definition from a data folder layout specification that it requires.
     *
     * @param serverName name of the server to route the request to
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/governance-definitions/{governanceDefinitionGUID}/data-folder-layout-definitions/{dataFolderLayoutSpecificationGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachDataFolderLayoutDefinition",
            description="Detach a governance definition from a data folder layout specification that it requires.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachDataFolderLayoutDefinition(@PathVariable String serverName,
                                                         @PathVariable String governanceDefinitionGUID,
                                                         @PathVariable String dataFolderLayoutSpecificationGUID,
                                                         @RequestBody (required = false)
                                                         DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachDataFolderLayoutDefinition(serverName, governanceDefinitionGUID, dataFolderLayoutSpecificationGUID, requestBody);
    }


    /**
     * Attach a data folder layout specification to a directory schema type whose path names were matched against it.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/directory-schema-type-definitions/{directorySchemaTypeGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkDirectorySchemaTypeDefinition",
            description="Attach a data folder layout specification to a directory schema type whose path names were matched against it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkDirectorySchemaTypeDefinition(@PathVariable String serverName,
                                                          @PathVariable String dataFolderLayoutSpecificationGUID,
                                                          @PathVariable String directorySchemaTypeGUID,
                                                          @RequestBody (required = false)
                                                          NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkDirectorySchemaTypeDefinition(serverName, dataFolderLayoutSpecificationGUID, directorySchemaTypeGUID, requestBody);
    }


    /**
     * Detach a data folder layout specification from a directory schema type whose path names were matched against it.
     *
     * @param serverName name of the server to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/data-folder-layout-specifications/{dataFolderLayoutSpecificationGUID}/directory-schema-type-definitions/{directorySchemaTypeGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachDirectorySchemaTypeDefinition",
            description="Detach a data folder layout specification from a directory schema type whose path names were matched against it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachDirectorySchemaTypeDefinition(@PathVariable String serverName,
                                                            @PathVariable String dataFolderLayoutSpecificationGUID,
                                                            @PathVariable String directorySchemaTypeGUID,
                                                            @RequestBody (required = false)
                                                            DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachDirectorySchemaTypeDefinition(serverName, dataFolderLayoutSpecificationGUID, directorySchemaTypeGUID, requestBody);
    }


    /**
     * Attach a path segment specification to a path segment attribute that describes files or directories that match it.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/path-segment-definitions/{pathSegmentAttributeGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkPathSegmentDefinition",
            description="Attach a path segment specification to a path segment attribute that describes files or directories that match it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse linkPathSegmentDefinition(@PathVariable String serverName,
                                                  @PathVariable String pathSegmentSpecificationGUID,
                                                  @PathVariable String pathSegmentAttributeGUID,
                                                  @RequestBody (required = false)
                                                  NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkPathSegmentDefinition(serverName, pathSegmentSpecificationGUID, pathSegmentAttributeGUID, requestBody);
    }


    /**
     * Detach a path segment specification from a path segment attribute that describes files or directories that match it.
     *
     * @param serverName name of the server to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/path-segment-specifications/{pathSegmentSpecificationGUID}/path-segment-definitions/{pathSegmentAttributeGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachPathSegmentDefinition",
            description="Detach a path segment specification from a path segment attribute that describes files or directories that match it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/5/0583-Folder-Layout-Semantics/"))

    public VoidResponse detachPathSegmentDefinition(@PathVariable String serverName,
                                                    @PathVariable String pathSegmentSpecificationGUID,
                                                    @PathVariable String pathSegmentAttributeGUID,
                                                    @RequestBody (required = false)
                                                    DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachPathSegmentDefinition(serverName, pathSegmentSpecificationGUID, pathSegmentAttributeGUID, requestBody);
    }
}
