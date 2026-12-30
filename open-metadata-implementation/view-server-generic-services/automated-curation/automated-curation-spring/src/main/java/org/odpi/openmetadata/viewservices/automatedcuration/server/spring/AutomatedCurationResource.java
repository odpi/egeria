/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project */
package org.odpi.openmetadata.viewservices.automatedcuration.server.spring;

import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.odpi.openmetadata.commonservices.ffdc.rest.*;
import org.odpi.openmetadata.frameworkservices.gaf.rest.EngineActionElementsResponse;
import org.odpi.openmetadata.frameworkservices.gaf.rest.InitiateEngineActionRequestBody;
import org.odpi.openmetadata.frameworkservices.gaf.rest.InitiateGovernanceActionProcessRequestBody;
import org.odpi.openmetadata.frameworkservices.gaf.rest.InitiateGovernanceActionTypeRequestBody;
import org.odpi.openmetadata.viewservices.automatedcuration.rest.TechnologyTypeHierarchyResponse;
import org.odpi.openmetadata.viewservices.automatedcuration.rest.TechnologyTypeReportResponse;
import org.odpi.openmetadata.viewservices.automatedcuration.rest.TechnologyTypeSummaryListResponse;
import org.odpi.openmetadata.viewservices.automatedcuration.server.AutomatedCurationRESTServices;
import org.springframework.web.bind.annotation.*;


/**
 * The AutomatedCurationResource provides the Spring API endpoints of the Automated Curation Open Metadata View Service (OMVS).
= */

@RestController
@RequestMapping("/servers/{serverName}/api/open-metadata/{urlMarker}")
@SecurityScheme(
        name = "BearerAuthorization",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer",
        in = SecuritySchemeIn.HEADER
)
@Tag(name="API: Automated Curation",
        description="Query the available automation services and governance actions that are available and set up and run the ones you are interested in.",
        externalDocs=@ExternalDocumentation(description="Further Information",
                url="https://egeria-project.org/services/omvs/automated-curation/overview/"))

public class AutomatedCurationResource
{

    private final AutomatedCurationRESTServices restAPI = new AutomatedCurationRESTServices();


    /**
     * Default constructor
     */
    public AutomatedCurationResource()
    {
    }


    /* =====================================================================================================================
     * The technology types provide the reference data to guide the curator.  They are extracted from the valid
     * values for deployedImplementationType
     */

    /**
     * Retrieve the list of deployed implementation type metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/technology-types/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findTechnologyTypes",
            description="Retrieve the list of technology types that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/deployed-implementation-type"))

    public TechnologyTypeSummaryListResponse findTechnologyTypes(@PathVariable String        serverName,
                                                                 @PathVariable String             urlMarker,
                                                                 @RequestBody  (required = false)
                                                                               SearchStringRequestBody requestBody)
    {
        return restAPI.findTechnologyTypes(serverName, urlMarker, requestBody);
    }


    /**
     * Retrieve the list of deployed implementation type metadata elements linked to a particular open metadata type.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param typeName does the value start with the supplied string?
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/open-metadata-types/{typeName}/technology-types")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getTechnologyTypesForOpenMetadataType",
            description="Retrieve the list of technology types that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types"))

    public TechnologyTypeSummaryListResponse getTechnologyTypesForOpenMetadataType(@PathVariable String serverName,
                                                                                   @PathVariable String             urlMarker,
                                                                                   @PathVariable String typeName,
                                                                                   @RequestBody(required = false)
                                                                                       ResultsRequestBody requestBody)
    {
        return restAPI.getTechnologyTypesForOpenMetadataType(serverName, urlMarker, typeName,  requestBody);
    }


    /**
     * Retrieve the requested deployed implementation type metadata element. There are no wildcards allowed in the name.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/technology-types/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getTechnologyTypeDetail",
            description="Retrieve the details of the named technology type. This name should be the name of the technology type and contain no wild cards.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/deployed-implementation-type"))

    public TechnologyTypeReportResponse getTechnologyTypeDetail(@PathVariable String            serverName,
                                                                @PathVariable String             urlMarker,
                                                                @RequestBody (required = false) FilterRequestBody requestBody)
    {
        return restAPI.getTechnologyTypeDetail(serverName, urlMarker, requestBody);
    }


    /**
     * Retrieve the requested deployed implementation type metadata element and its subtypes.  A mermaid version if the hierarchy is also returned.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/technology-types/hierarchy")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getTechnologyTypeHierarchy",
            description="Retrieve the details of the named technology type. This name should be the name of the technology type and contain no wild cards. A summary of the technology type is returned with its subtypes.  A mermaid version if the hierarchy is also returned.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/deployed-implementation-type"))

    public TechnologyTypeHierarchyResponse getTechnologyTypeHierarchy(@PathVariable String            serverName,
                                                                      @PathVariable String             urlMarker,
                                                                      @RequestBody (required = false)
                                                                          FilterRequestBody requestBody)
    {
        return restAPI.getTechnologyTypeHierarchy(serverName, urlMarker, requestBody);
    }


    /**
     * Retrieve the elements for the requested deployed implementation type. There are no wildcards allowed in the name.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param requestBody the deployedImplementationType to search for
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/technology-types/elements")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getTechnologyTypeElements",
            description="Retrieve the elements for the requested deployed implementation type. There are no wildcards allowed in the name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/deployed-implementation-type"))

    public OpenMetadataRootElementsResponse getTechnologyTypeElements(@PathVariable String            serverName,
                                                                      @PathVariable String            urlMarker,
                                                                      @RequestBody (required = false) FilterRequestBody requestBody)
    {
        return restAPI.getTechnologyTypeElements(serverName, urlMarker, requestBody);
    }



    /* =====================================================================================================================
     * Catalog templates make it easy to create new complex objects such as assets.
     */

    /**
     * Create a new element from a template.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param requestBody information about the template
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/catalog-templates/new-element")
    @SecurityRequirement(name = "BearerAuthorization")
    @Operation(summary="createElementFromTemplate",
            description="Create a new element from a template.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/features/templated-cataloguing/overview/"))

    public GUIDResponse createElementFromTemplate(@PathVariable String              serverName,
                                                  @PathVariable String             urlMarker,
                                                  @RequestBody  TemplateRequestBody requestBody)
    {
        return restAPI.createElementFromTemplate(serverName, urlMarker, requestBody);
    }


    /**
     * Update an existing element using the properties and classifications of a template.  The template's
     * placeholders are replaced by the placeholderPropertyValues in the request body, and any properties in the
     * request body take precedence over the template's.  The element keeps its own qualified name unless the
     * request body's properties include one.
     *
     * @param serverName name of the service to route the request to
     * @param urlMarker  view service URL marker
     * @param templateGUID unique identifier of the template
     * @param elementGUID unique identifier of the element to update
     * @param requestBody options, placeholder values and optional properties
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/catalog-templates/{templateGUID}/update-element/{elementGUID}")
    @SecurityRequirement(name = "BearerAuthorization")
    @Operation(summary="updateElementFromTemplate",
            description="Update an existing element using the properties and classifications of a template.  The template's placeholders are replaced by the placeholderPropertyValues in the request body, and any properties in the request body take precedence over the template's.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/features/templated-cataloguing/overview/"))

    public VoidResponse updateElementFromTemplate(@PathVariable String                        serverName,
                                                  @PathVariable String                        urlMarker,
                                                  @PathVariable String                        templateGUID,
                                                  @PathVariable String                        elementGUID,
                                                  @RequestBody (required = false) UpdateWithTemplateRequestBody requestBody)
    {
        return restAPI.updateElementFromTemplate(serverName, urlMarker, templateGUID, elementGUID, requestBody);
    }


    /* =====================================================================================================================
     * Manage client-side secrets
     */

    /**
     * Creates or replaces the details of a client-side secret in the requested secret store.
     *
     * @param serverName       name of called server
     * @param secretsStoreGUID unique identifier of secret store asset
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param urlMarker        view service URL marker
     * @param requestBody      details of the secrets collection
     * @return a list of projects
     * InvalidParameterException  one of the parameters is null or invalid.
     * PropertyServerException    a problem retrieving information from the property server(s).
     * UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping("/secrets-stores/{secretsStoreGUID}/client-side-secret/save")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary = "saveClientSideSecret",
            description = "Creates or replaces the details of a client-side secret in the requested secret store.",
            externalDocs = @ExternalDocumentation(description = "Further Information",
                    url = "https://egeria-project.org/concepts/client-side-secret"))

    public VoidResponse saveClientSideSecret(@PathVariable String serverName,
                                             @PathVariable String urlMarker,
                                             @PathVariable String secretsStoreGUID,
                                             @RequestParam(required = false) String connectionName,
                                             @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                             @RequestBody(required = false) SecretsCollectionRequestBody requestBody)
    {
        return restAPI.saveClientSideSecret(serverName, urlMarker, secretsStoreGUID, connectionName, strictConnectionName, requestBody);
    }


    /**
     * Deletes a client-side secret from the requested secret store.
     *
     * @param serverName       name of called server
     * @param secretsStoreGUID unique identifier of secret store asset
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param urlMarker        view service URL marker
     * @param requestBody      details of the secrets collection
     * @return a list of projects
     * InvalidParameterException  one of the parameters is null or invalid.
     * PropertyServerException    a problem retrieving information from the property server(s).
     * UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping("/secrets-stores/{secretsStoreGUID}/client-side-secret/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary = "deleteClientSideSecret",
            description = "Deletes a client-side secret from the requested secret store.",
            externalDocs = @ExternalDocumentation(description = "Further Information",
                    url = "https://egeria-project.org/concepts/client-side-secret"))

    public VoidResponse deleteClientSideSecret(@PathVariable String serverName,
                                               @PathVariable String urlMarker,
                                               @PathVariable String secretsStoreGUID,
                                               @RequestParam(required = false) String connectionName,
                                               @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                               @RequestBody(required = false) NameRequestBody requestBody)
    {
        return restAPI.deleteClientSideSecret(serverName, urlMarker, secretsStoreGUID, connectionName, strictConnectionName, requestBody);
    }


    /* =====================================================================================================================
     * Execute governance actions
     */

    /**
     * Create an engine action in the metadata store that will trigger the governance service
     * associated with the supplied request type.  The engine action remains to act as a record
     * of the actions taken for auditing.
     *
     * @param serverName     name of server instance to route request to
     * @param urlMarker  view service URL marker
     * @param governanceEngineName name of the governance engine that should execute the request
     * @param requestBody properties for the engine action and to pass to the governance service
     *
     * @return unique identifier of the engine action or
     *  InvalidParameterException null qualified name
     *  UserNotAuthorizedException the caller is not authorized to create an engine action
     *  PropertyServerException a problem with the metadata store
     */
    @PostMapping(path = "/governance-engines/{governanceEngineName}/engine-actions/initiate")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="initiateEngineAction",
            description="Create an engine action in the metadata store that will trigger the governance service associated with the supplied request type.  The engine action remains to act as a record of the actions taken for auditing.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/engine-action"))

    public GUIDResponse initiateEngineAction(@PathVariable String                          serverName,
                                             @PathVariable String             urlMarker,
                                             @PathVariable String                          governanceEngineName,
                                             @RequestBody  InitiateEngineActionRequestBody requestBody)
    {
        return restAPI.initiateEngineAction(serverName, urlMarker, governanceEngineName, requestBody);
    }


    /**
     * Using the named governance action process as a template, initiate a chain of engine actions.
     *
     * @param serverName     name of server instance to route request to
     * @param urlMarker  view service URL marker
     * @param requestBody properties to initiate the new instance of the engine action
     *
     * @return unique identifier of the first engine action of the process or
     *  InvalidParameterException null or unrecognized qualified name of the process
     *  UserNotAuthorizedException the caller is not authorized to create a governance action process
     *  PropertyServerException a problem with the metadata store
     */
    @PostMapping(path = "/governance-action-types/initiate")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="initiateGovernanceActionType",
            description="Using the named governance action type as a template, initiate an engine action.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-action-type"))

    public GUIDResponse initiateGovernanceActionType(@PathVariable String                          serverName,
                                                     @PathVariable String             urlMarker,
                                                     @RequestBody InitiateGovernanceActionTypeRequestBody requestBody)
    {
        return restAPI.initiateGovernanceActionType(serverName, urlMarker, requestBody);
    }


    /**
     * Using the named governance action process as a template, initiate a chain of engine actions.
     *
     * @param serverName     name of server instance to route request to
     * @param urlMarker  view service URL marker
     * @param requestBody properties to initiate the new instance of the process
     *
     * @return unique identifier of the governance action process instance or
     *  InvalidParameterException null or unrecognized qualified name of the process
     *  UserNotAuthorizedException the caller is not authorized to create a governance action process
     *  PropertyServerException a problem with the metadata store
     */
    @PostMapping(path = "/governance-action-processes/initiate")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="initiateGovernanceActionProcess",
            description="Using the named governance action process as a template, initiate a chain of engine actions.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-action-process"))

    public GUIDResponse initiateGovernanceActionProcess(@PathVariable String                             serverName,
                                                        @PathVariable String             urlMarker,
                                                        @RequestBody InitiateGovernanceActionProcessRequestBody requestBody)
    {
        return restAPI.initiateGovernanceActionProcess(serverName, urlMarker, requestBody);
    }


    /**
     * Request that an engine action request is cancelled and any running governance service is stopped.
     *
     * @param serverName     name of server instance to route request to
     * @param urlMarker  view service URL marker
     * @param engineActionGUID identifier of the engine action request.
     *
     * @return engine action properties and status or
     *  InvalidParameterException one of the parameters is null or invalid.
     *  UserNotAuthorizedException the user is not authorized to issue this request.
     *  PropertyServerException there was a problem detected by the metadata store.
     */
    @PostMapping(path = "/engine-actions/{engineActionGUID}/cancel")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="cancelEngineAction",
            description="Request that an engine action request is cancelled and any running governance service is stopped.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/engine-action"))

    public VoidResponse cancelEngineAction(@PathVariable String serverName,
                                           @PathVariable String             urlMarker,
                                           @PathVariable String engineActionGUID)
    {
        return restAPI.cancelEngineAction(serverName, urlMarker, engineActionGUID);
    }


    /**
     * Request that a running governance action process instance is cancelled.  Each of its engine actions
     * that has not yet finished is cancelled, and any governance service running one of them is stopped.
     * Engine actions that have already finished are left unchanged.
     *
     * @param serverName     name of server instance to route request to
     * @param urlMarker  view service URL marker
     * @param processInstanceGUID identifier of the governance action process instance - this is returned
     *                            by initiateGovernanceActionProcess.
     *
     * @return void or
     *  InvalidParameterException one of the parameters is null or invalid.
     *  UserNotAuthorizedException the user is not authorized to issue this request.
     *  PropertyServerException there was a problem detected by the metadata store.
     */
    @PostMapping(path = "/governance-action-process-instances/{processInstanceGUID}/cancel")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="cancelGovernanceActionProcess",
            description="Request that a running governance action process instance is cancelled.  Each of its engine actions that has not yet finished is cancelled, and any governance service running one of them is stopped.  Engine actions that have already finished are left unchanged.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-action-process"))

    public VoidResponse cancelGovernanceActionProcess(@PathVariable String serverName,
                                                      @PathVariable String urlMarker,
                                                      @PathVariable String processInstanceGUID)
    {
        return restAPI.cancelGovernanceActionProcess(serverName, urlMarker, processInstanceGUID);
    }


    /**
     * Retrieve the engine actions that are still in process.
     *
     * @param serverName     name of server instance to route request to
     * @param urlMarker  view service URL marker
     * @param startFrom starting from position
     * @param pageSize maximum elements to return
     *
     * @return list of engine action elements or
     *  InvalidParameterException one of the parameters is null or invalid.
     *  UserNotAuthorizedException the user is not authorized to issue this request.
     *  PropertyServerException there was a problem detected by the metadata store.
     */
    @GetMapping(path = "/engine-actions/active")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getActiveEngineActions",
            description="Retrieve the engine actions that are still in process.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/engine-action"))

    public EngineActionElementsResponse getActiveEngineActions(@PathVariable String serverName,
                                                               @PathVariable String             urlMarker,
                                                               @RequestParam(required = false, defaultValue = "0") int    startFrom,
                                                               @RequestParam(required = false, defaultValue = "0") int    pageSize)
    {
        return restAPI.getActiveEngineActions(serverName, urlMarker, startFrom, pageSize);
    }
}
