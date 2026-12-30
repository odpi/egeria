/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservices.securityofficer.server.spring;

import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.odpi.openmetadata.commonservices.ffdc.rest.*;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountType;
import org.odpi.openmetadata.viewservices.securityofficer.server.SecurityOfficerRESTServices;
import org.springframework.web.bind.annotation.*;


/**
 * The SecurityOfficerResource provides part of the server-side implementation of the Security Officer OMVS.
 */
@RestController
@RequestMapping("/servers/{serverName}/api/open-metadata/security-officer")
@SecurityScheme(
        name = "BearerAuthorization",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer",
        in = SecuritySchemeIn.HEADER
)
@Tag(name="API: Security Officer", description="Supports a Security Officer as they lead the security governance program.  This builds on the capabilities of the Governance Officer OMVS.",
        externalDocs=@ExternalDocumentation(description="Further Information",
                url="https://egeria-project.org/services/omvs/security-officer/overview/"))

public class SecurityOfficerResource
{
    private final SecurityOfficerRESTServices restAPI = new SecurityOfficerRESTServices();

    /**
     * Default constructor
     */
    public SecurityOfficerResource()
    {
    }


    /**
     * Set up or update a user account in the platform metadata security connector.  The user requires operator permission for the platform unless it is their own user account they are retrieving.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param requestBody requestBody used to create and configure the connector that performs platform security
     * @return void response
     */
    @PostMapping(path = "/platforms/{platformGUID}/user-accounts")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="setUserAccount",
            description="Set up or update a user account in the platform metadata security connector.  The user requires operator permission for the platform unless it is their own user account they are retrieving.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/services/platform-services/overview"))

    public VoidResponse setUserAccount(@PathVariable String serverName,
                                       @PathVariable String platformGUID,
                                       @RequestParam(required = false) String connectionName,
                                       @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                       @RequestBody(required = false) UserAccountRequestBody requestBody)
    {
        return restAPI.setUserAccount(serverName, platformGUID, connectionName, strictConnectionName, requestBody);
    }


    /**
     * Return the user account object for the requested user from the platform metadata security connector.  Null is returned if no platform security or user account has been set up.
     * The user requires operator permission for the platform unless it is their own user account they are retrieving.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param accountUserId    user id of the account
     * @return user account response
     */
    @GetMapping(path = "/platforms/{platformGUID}/user-accounts/{accountUserId}")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getUserAccount",
            description="Return the user account object for the requested user from the platform metadata security connector.  Null is returned if no platform security or user account has been set up.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/features/metadata-security/overview/"))


    public UserAccountResponse getUserAccount(@PathVariable String serverName,
                                              @PathVariable String platformGUID,
                                              @RequestParam(required = false) String connectionName,
                                              @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                              @PathVariable String accountUserId)
    {
        return restAPI.getUserAccount(serverName, platformGUID, connectionName, strictConnectionName, accountUserId);
    }


    /**
     * Clear the account for a user with the platform security connector.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param accountUserId    user id of the account
     * @return void response
     */
    @DeleteMapping(path = "/platforms/{platformGUID}/user-accounts/{accountUserId}")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteUserAccount",
            description="Clear the account for a user with the platform security connector.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/services/platform-services/overview/"))

    public  VoidResponse deleteUserAccount(@PathVariable String serverName,
                                           @PathVariable String platformGUID,
                                           @RequestParam(required = false) String connectionName,
                                           @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                           @PathVariable String accountUserId)
    {
        return restAPI.deleteUserAccount(serverName, platformGUID, connectionName, strictConnectionName, accountUserId);
    }


    /**
     * Add a user as a direct member of a security list (a security role or group) in the platform security
     * connector, leaving the rest of their account unchanged.  Nothing changes if the user is already a direct
     * member.  The user must have an account and the security list must already be defined.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param accountUserId    user id of the account
     * @param securityListName name of the security list
     * @return void response
     */
    @PostMapping(path = "/platforms/{platformGUID}/user-accounts/{accountUserId}/security-lists/{securityListName}/add")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="addUserToSecurityList",
            description="Add a user as a direct member of a security list (a security role or group) in the platform security connector, leaving the rest of their account unchanged.",
            externalDocs=@ExternalDocumentation(description="Metadata Security",
                    url="https://egeria-project.org/features/metadata-security/overview/"))

    public VoidResponse addUserToSecurityList(@PathVariable String serverName,
                                              @PathVariable String platformGUID,
                                              @RequestParam(required = false) String connectionName,
                                              @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                              @PathVariable String accountUserId,
                                              @PathVariable String securityListName)
    {
        return restAPI.addUserToSecurityList(serverName, platformGUID, connectionName, strictConnectionName, accountUserId, securityListName);
    }


    /**
     * Remove a user's membership of a security list (a security role or group) in the platform security
     * connector, leaving the rest of their account unchanged.  Nothing changes if the user is not a member.
     * A membership the user only has through a nested list cannot be removed this way.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param accountUserId    user id of the account
     * @param securityListName name of the security list
     * @return void response
     */
    @PostMapping(path = "/platforms/{platformGUID}/user-accounts/{accountUserId}/security-lists/{securityListName}/remove")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="removeUserFromSecurityList",
            description="Remove a user's membership of a security list (a security role or group) in the platform security connector, leaving the rest of their account unchanged.  A membership the user only has through a nested list cannot be removed this way.",
            externalDocs=@ExternalDocumentation(description="Metadata Security",
                    url="https://egeria-project.org/features/metadata-security/overview/"))

    public VoidResponse removeUserFromSecurityList(@PathVariable String serverName,
                                                   @PathVariable String platformGUID,
                                                   @RequestParam(required = false) String connectionName,
                                                   @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                                   @PathVariable String accountUserId,
                                                   @PathVariable String securityListName)
    {
        return restAPI.removeUserFromSecurityList(serverName, platformGUID, connectionName, strictConnectionName, accountUserId, securityListName);
    }



    /**
     * Set up or update a security access control in the platform metadata security connector.
     * The user requires operator permission for the platform.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param requestBody requestBody used to create and configure the connector that performs platform security
     * @return void response
     */
    @PostMapping(path = "/platforms/{platformGUID}/security-access-control")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="setSecurityAccessControl",
            description="Set up or update a security access control in the platform metadata security connector to control access to open metadata.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/services/platform-services/overview"))

    public VoidResponse setSecurityAccessControl(@PathVariable String serverName,
                                                 @PathVariable String platformGUID,
                                                 @RequestParam(required = false) String connectionName,
                                                 @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                                 @RequestBody(required = false) SecurityAccessControlRequestBody requestBody)
    {
        return restAPI.setSecurityAccessControl(serverName, platformGUID, connectionName, strictConnectionName, requestBody);
    }


    /**
     * Return the security access control object from the platform metadata security connector.  Null is returned if no control has been set up.
     * The user requires operator permission for the platform.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param controlName    name of the control
     * @return user account response
     */
    @GetMapping(path = "/platforms/{platformGUID}/security-access-control/{controlName}")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getSecurityAccessControl",
            description="Return the security access control object from the platform metadata security connector.  Null is returned if no platform security or control has been set up.",
            externalDocs=@ExternalDocumentation(description="Metadata Security",
                    url="https://egeria-project.org/features/metadata-security/overview/"))


    public SecurityAccessControlResponse getSecurityAccessControl(@PathVariable String serverName,
                                                                  @PathVariable String platformGUID,
                                                                  @RequestParam(required = false) String connectionName,
                                                                  @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                                                  @PathVariable String controlName)
    {
        return restAPI.getSecurityAccessControl(serverName, platformGUID, connectionName, strictConnectionName, controlName);
    }


    /**
     * Clear the named security access control with the platform security connector.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param controlName    name of the control
     * @return void response
     */
    @DeleteMapping(path = "/platforms/{platformGUID}/security-access-control/{controlName}")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteSecurityAccessControl",
            description="Clear the security access control with the platform security connector.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/services/platform-services/overview/"))

    public  VoidResponse deleteSecurityAccessControl(@PathVariable String serverName,
                                                     @PathVariable String platformGUID,
                                                     @RequestParam(required = false) String connectionName,
                                                     @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                                     @PathVariable String controlName)
    {
        return restAPI.deleteSecurityAccessControl(serverName, platformGUID, connectionName, strictConnectionName, controlName);
    }


    /**
     * Return the list of users registered with the platform security connector.
     *
     * @param serverName  name of called server
     * @param platformGUID unique identifier of the platform
     * @param connectionName name of the connection to use if the asset has more than one (optional - see ResourceConnection)
     * @param strictConnectionName should the request fail if the named connection is not available?
     * @param status status of the user - or null for any status
     * @param type   type of user - or null for any type
     * @return list of matching userIds in the user directory
     */
    @GetMapping(path = "/platforms/{platformGUID}/user-accounts")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getUserList",
            description="Return the list of users registered with the platform security connector.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/services/platform-services/overview/"))

    public NameListResponse getUserList(@PathVariable String serverName,
                                        @PathVariable String platformGUID,
                                        @RequestParam(required = false) String connectionName,
                                        @RequestParam(required = false, defaultValue = "false") boolean strictConnectionName,
                                        @RequestParam(required = false) UserAccountStatus status,
                                        @RequestParam(required = false) UserAccountType type)
    {
        return restAPI.getUserList(serverName, platformGUID, connectionName, strictConnectionName, status, type);
    }



    /**
     * Attach a nested governance zone to a broader governance zone definition.
     *
     * @param serverName         name of called server
     * @param governanceZoneGUID  unique identifier of the first governance zone definition
     * @param nestedGovernanceZoneGUID      unique identifier of the second governance zone definition
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/governance-zones/{governanceZoneGUID}/governance-zone-hierarchies/{nestedGovernanceZoneGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkGovernanceZones",
            description="Attach a nested governance zone to a broader governance zone definition.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-zone"))

    public VoidResponse linkGovernanceZones(@PathVariable
                                         String                  serverName,
                                         @PathVariable
                                         String                  governanceZoneGUID,
                                         @PathVariable
                                         String                  nestedGovernanceZoneGUID,
                                         @RequestBody (required = false)
                                         NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkGovernanceZones(serverName, governanceZoneGUID, nestedGovernanceZoneGUID, requestBody);
    }


    /**
     * Detach a governance zone definition from a hierarchical relationship.
     *
     * @param serverName         name of called server
     * @param governanceZoneGUID  unique identifier of the first governance zone definition
     * @param nestedGovernanceZoneGUID      unique identifier of the second governance zone definition
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    @PostMapping(path = "/governance-zones/{governanceZoneGUID}/governance-zone-hierarchies/{nestedGovernanceZoneGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachGovernanceZones",
            description="Detach a nested governance zone from a broader governance zone definition.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-zone"))

    public VoidResponse detachGovernanceZones(@PathVariable
                                           String                    serverName,
                                           @PathVariable
                                           String governanceZoneGUID,
                                           @PathVariable
                                           String nestedGovernanceZoneGUID,
                                           @RequestBody (required = false)
                                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachGovernanceZones(serverName, governanceZoneGUID, nestedGovernanceZoneGUID, requestBody);
    }

    /**
     * Attach a security access control to the secrets collection that defines it.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/resource-permissions/{securityAccessControlGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkResourcePermissions",
            description="Attach a security access control to the secrets collection that defines it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse linkResourcePermissions(@PathVariable String serverName,
                                                @PathVariable String secretsCollectionGUID,
                                                @PathVariable String securityAccessControlGUID,
                                                @RequestBody (required = false)
                                                NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkResourcePermissions(serverName, secretsCollectionGUID, securityAccessControlGUID, requestBody);
    }


    /**
     * Detach a security access control from the secrets collection that defined it.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/resource-permissions/{securityAccessControlGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachResourcePermissions",
            description="Detach a security access control from the secrets collection that defined it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse detachResourcePermissions(@PathVariable String serverName,
                                                  @PathVariable String secretsCollectionGUID,
                                                  @PathVariable String securityAccessControlGUID,
                                                  @RequestBody (required = false)
                                                  DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachResourcePermissions(serverName, secretsCollectionGUID, securityAccessControlGUID, requestBody);
    }


    /**
     * Attach a security list to the secrets collection that lists it.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityListGUID unique identifier of the security list
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/security-lists/{securityListGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkSecretsCollectionSecurityList",
            description="Attach a security list to the secrets collection that lists it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse linkSecretsCollectionSecurityList(@PathVariable String serverName,
                                                          @PathVariable String secretsCollectionGUID,
                                                          @PathVariable String securityListGUID,
                                                          @RequestBody (required = false)
                                                          NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkSecretsCollectionSecurityList(serverName, secretsCollectionGUID, securityListGUID, requestBody);
    }


    /**
     * Detach a security list from the secrets collection that listed it.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityListGUID unique identifier of the security list
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/security-lists/{securityListGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachSecretsCollectionSecurityList",
            description="Detach a security list from the secrets collection that listed it.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse detachSecretsCollectionSecurityList(@PathVariable String serverName,
                                                            @PathVariable String secretsCollectionGUID,
                                                            @PathVariable String securityListGUID,
                                                            @RequestBody (required = false)
                                                            DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachSecretsCollectionSecurityList(serverName, secretsCollectionGUID, securityListGUID, requestBody);
    }


    /**
     * Attach a user identity to the secrets collection that configures its account.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param userIdentityGUID unique identifier of the user identity
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/user-accounts/{userIdentityGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkUserAccount",
            description="Attach a user identity to the secrets collection that configures its account.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse linkUserAccount(@PathVariable String serverName,
                                        @PathVariable String secretsCollectionGUID,
                                        @PathVariable String userIdentityGUID,
                                        @RequestBody (required = false)
                                        NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkUserAccount(serverName, secretsCollectionGUID, userIdentityGUID, requestBody);
    }


    /**
     * Detach a user identity from the secrets collection that configured its account.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param userIdentityGUID unique identifier of the user identity
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/user-accounts/{userIdentityGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachUserAccount",
            description="Detach a user identity from the secrets collection that configured its account.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse detachUserAccount(@PathVariable String serverName,
                                          @PathVariable String secretsCollectionGUID,
                                          @PathVariable String userIdentityGUID,
                                          @RequestBody (required = false)
                                          DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachUserAccount(serverName, secretsCollectionGUID, userIdentityGUID, requestBody);
    }


    /**
     * Attach a security list to a security access control that uses it.  This multi-link relationship always creates a new relationship and returns its unique identifier.
     *
     * @param serverName name of the server to route the request to
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param securityListGUID unique identifier of the security list
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/security-access-controls/{securityAccessControlGUID}/associated-security-lists/{securityListGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkAssociatedSecurityList",
            description="Attach a security list to a security access control that uses it.  This multi-link relationship always creates a new relationship and returns its unique identifier.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/security-access-control"))

    public GUIDResponse linkAssociatedSecurityList(@PathVariable String serverName,
                                                   @PathVariable String securityAccessControlGUID,
                                                   @PathVariable String securityListGUID,
                                                   @RequestBody (required = false)
                                                   NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkAssociatedSecurityList(serverName, securityAccessControlGUID, securityListGUID, requestBody);
    }



    /**
     * Update the properties of an associated security list relationship.
     *
     * @param serverName name of the server to route the request to
     * @param associatedSecurityListRelationshipGUID unique identifier of the relationship
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/associated-security-lists/{associatedSecurityListRelationshipGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updateAssociatedSecurityList",
            description="Update the properties of an associated security list relationship.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/security-access-control"))

    public VoidResponse updateAssociatedSecurityList(@PathVariable String serverName,
                                                     @PathVariable String associatedSecurityListRelationshipGUID,
                                                     @RequestBody (required = false)
                                                     UpdateRelationshipRequestBody requestBody)
    {
        return restAPI.updateAssociatedSecurityList(serverName, associatedSecurityListRelationshipGUID, requestBody);
    }



    /**
     * Remove an associated security list relationship.
     *
     * @param serverName name of the server to route the request to
     * @param associatedSecurityListRelationshipGUID unique identifier of the relationship
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/associated-security-lists/{associatedSecurityListRelationshipGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachAssociatedSecurityList",
            description="Remove an associated security list relationship.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/security-access-control"))

    public VoidResponse detachAssociatedSecurityList(@PathVariable String serverName,
                                                     @PathVariable String associatedSecurityListRelationshipGUID,
                                                     @RequestBody (required = false)
                                                     DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachAssociatedSecurityList(serverName, associatedSecurityListRelationshipGUID, requestBody);
    }

    /**
     * Classify a secrets collection with a profile of the user accounts that it holds.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/user-account-profile")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="setUserAccountProfile",
            description="Classify a secrets collection with a profile of the user accounts that it holds.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse setUserAccountProfile(@PathVariable String serverName,
                                              @PathVariable String secretsCollectionGUID,
                                              @RequestBody (required = false)
                                              NewClassificationRequestBody requestBody)
    {
        return restAPI.setUserAccountProfile(serverName, secretsCollectionGUID, requestBody);
    }


    /**
     * Remove the user account profile from a secrets collection.
     *
     * @param serverName name of the server to route the request to
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/secrets-collections/{secretsCollectionGUID}/user-account-profile/remove")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="clearUserAccountProfile",
            description="Remove the user account profile from a secrets collection.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/"))

    public VoidResponse clearUserAccountProfile(@PathVariable String serverName,
                                                @PathVariable String secretsCollectionGUID,
                                                @RequestBody (required = false)
                                                DeleteClassificationRequestBody requestBody)
    {
        return restAPI.clearUserAccountProfile(serverName, secretsCollectionGUID, requestBody);
    }

    /**
     * Classify a governance zone with a profile of its membership.
     *
     * @param serverName name of the server to route the request to
     * @param governanceZoneGUID unique identifier of the governance zone
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/governance-zones/{governanceZoneGUID}/zone-membership-profile")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="setZoneMembershipProfile",
            description="Classify a governance zone with a profile of its membership.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-zone"))

    public VoidResponse setZoneMembershipProfile(@PathVariable String serverName,
                                                 @PathVariable String governanceZoneGUID,
                                                 @RequestBody (required = false)
                                                 NewClassificationRequestBody requestBody)
    {
        return restAPI.setZoneMembershipProfile(serverName, governanceZoneGUID, requestBody);
    }


    /**
     * Remove the zone membership profile from a governance zone.
     *
     * @param serverName name of the server to route the request to
     * @param governanceZoneGUID unique identifier of the governance zone
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/governance-zones/{governanceZoneGUID}/zone-membership-profile/remove")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="clearZoneMembershipProfile",
            description="Remove the zone membership profile from a governance zone.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/concepts/governance-zone"))

    public VoidResponse clearZoneMembershipProfile(@PathVariable String serverName,
                                                   @PathVariable String governanceZoneGUID,
                                                   @RequestBody (required = false)
                                                   DeleteClassificationRequestBody requestBody)
    {
        return restAPI.clearZoneMembershipProfile(serverName, governanceZoneGUID, requestBody);
    }


    /**
     * Create a statement of applicability.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createStatementOfApplicability",
            description="Create a statement of applicability.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public GUIDResponse createStatementOfApplicability(@PathVariable String serverName,
                                                       @RequestBody (required = false)
                                                       NewElementRequestBody requestBody)
    {
        return restAPI.createStatementOfApplicability(serverName, requestBody);
    }


    /**
     * Create a new metadata element to represent a statement of applicability using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/from-template")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="createStatementOfApplicabilityFromTemplate",
            description="Create a new metadata element to represent a statement of applicability using an existing metadata element as a template.  The template defines additional classifications and relationships that should be added to the new element.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public GUIDResponse createStatementOfApplicabilityFromTemplate(@PathVariable String serverName,
                                                                   @RequestBody (required = false)
                                                                   TemplateRequestBody requestBody)
    {
        return restAPI.createStatementOfApplicabilityFromTemplate(serverName, requestBody);
    }


    /**
     * Update the properties of a statement of applicability.
     *
     * @param serverName name of the server to route the request to
     * @param statementOfApplicabilityGUID unique identifier of the statement of applicability
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/{statementOfApplicabilityGUID}/update")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="updateStatementOfApplicability",
            description="Update the properties of a statement of applicability.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public BooleanResponse updateStatementOfApplicability(@PathVariable String serverName,
                                                          @PathVariable String statementOfApplicabilityGUID,
                                                          @RequestBody (required = false)
                                                          UpdateElementRequestBody requestBody)
    {
        return restAPI.updateStatementOfApplicability(serverName, statementOfApplicabilityGUID, requestBody);
    }


    /**
     * Delete a statement of applicability.
     *
     * @param serverName name of the server to route the request to
     * @param statementOfApplicabilityGUID unique identifier of the statement of applicability
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/{statementOfApplicabilityGUID}/delete")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="deleteStatementOfApplicability",
            description="Delete a statement of applicability.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public VoidResponse deleteStatementOfApplicability(@PathVariable String serverName,
                                                       @PathVariable String statementOfApplicabilityGUID,
                                                       @RequestBody (required = false)
                                                       DeleteElementRequestBody requestBody)
    {
        return restAPI.deleteStatementOfApplicability(serverName, statementOfApplicabilityGUID, requestBody);
    }


    /**
     * Returns the list of statements of applicability with a particular name.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/by-name")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getStatementsOfApplicabilityByName",
            description="Returns the list of statements of applicability with a particular name.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public OpenMetadataRootElementsResponse getStatementsOfApplicabilityByName(@PathVariable String serverName,
                                                                               @RequestBody (required = false)
                                                                               FilterRequestBody requestBody)
    {
        return restAPI.getStatementsOfApplicabilityByName(serverName, requestBody);
    }


    /**
     * Retrieve the list of statement of applicability metadata elements that contain the search string.
     *
     * @param serverName name of the server to route the request to
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/by-search-string")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="findStatementsOfApplicability",
            description="Retrieve the list of statement of applicability metadata elements that contain the search string.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public OpenMetadataRootElementsResponse findStatementsOfApplicability(@PathVariable String serverName,
                                                                          @RequestBody (required = false)
                                                                          SearchStringRequestBody requestBody)
    {
        return restAPI.findStatementsOfApplicability(serverName, requestBody);
    }


    /**
     * Return the properties of a specific statement of applicability.
     *
     * @param serverName name of the server to route the request to
     * @param statementOfApplicabilityGUID unique identifier of the statement of applicability
     * @param requestBody properties for the request
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/{statementOfApplicabilityGUID}/retrieve")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="getStatementOfApplicabilityByGUID",
            description="Return the properties of a specific statement of applicability.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public OpenMetadataRootElementResponse getStatementOfApplicabilityByGUID(@PathVariable String serverName,
                                                                             @PathVariable String statementOfApplicabilityGUID,
                                                                             @RequestBody (required = false)
                                                                             GetRequestBody requestBody)
    {
        return restAPI.getStatementOfApplicabilityByGUID(serverName, statementOfApplicabilityGUID, requestBody);
    }


    /**
     * Link a control from a standard to a statement of applicability, recording whether the control applies, why,
     * and how far it has been implemented.  Linking a control that is already linked updates the properties of the
     * existing relationship.
     *
     * @param serverName name of the server to route the request to
     * @param statementOfApplicabilityGUID unique identifier of the statement of applicability
     * @param controlGUID unique identifier of the governance definition describing the control
     * @param requestBody properties for the relationship
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/{statementOfApplicabilityGUID}/control-applicability/{controlGUID}/attach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="linkControlApplicability",
            description="Link a control from a standard to a statement of applicability, recording whether the control applies, why, and how far it has been implemented.  Linking a control that is already linked updates the properties of the existing relationship.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public VoidResponse linkControlApplicability(@PathVariable String serverName,
                                                 @PathVariable String statementOfApplicabilityGUID,
                                                 @PathVariable String controlGUID,
                                                 @RequestBody (required = false)
                                                 NewRelationshipRequestBody requestBody)
    {
        return restAPI.linkControlApplicability(serverName, statementOfApplicabilityGUID, controlGUID, requestBody);
    }


    /**
     * Remove a control from a statement of applicability.
     *
     * @param serverName name of the server to route the request to
     * @param statementOfApplicabilityGUID unique identifier of the statement of applicability
     * @param controlGUID unique identifier of the governance definition describing the control
     * @param requestBody delete options
     *
     * @return response object
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    @PostMapping(path = "/statements-of-applicability/{statementOfApplicabilityGUID}/control-applicability/{controlGUID}/detach")
    @SecurityRequirement(name = "BearerAuthorization")

    @Operation(summary="detachControlApplicability",
            description="Remove a control from a statement of applicability.",
            externalDocs=@ExternalDocumentation(description="Further Information",
                    url="https://egeria-project.org/types/4/0423-Security-Definitions/"))

    public VoidResponse detachControlApplicability(@PathVariable String serverName,
                                                   @PathVariable String statementOfApplicabilityGUID,
                                                   @PathVariable String controlGUID,
                                                   @RequestBody (required = false)
                                                   DeleteRelationshipRequestBody requestBody)
    {
        return restAPI.detachControlApplicability(serverName, statementOfApplicabilityGUID, controlGUID, requestBody);
    }
}
