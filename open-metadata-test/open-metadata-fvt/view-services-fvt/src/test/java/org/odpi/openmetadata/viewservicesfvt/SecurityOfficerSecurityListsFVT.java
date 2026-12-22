/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservicesfvt;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adminservices.configuration.registration.ViewServiceDescription;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStoreConfigurationProperty;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStorePurpose;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.EmbeddedConnection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.VirtualConnection;
import org.odpi.openmetadata.platformservices.client.PlatformServicesClient;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * SecurityOfficerSecurityListsFVT covers the Security Officer requests that add a user to, and remove a user from,
 * a security list in the user directory of a running OMAG Server Platform.
 * <br>
 * This suite's platform normally has no metadata security connector.  This class catalogues the platform and gives
 * it a security connector with a user directory of its own, then takes the security connector away again.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class SecurityOfficerSecurityListsFVT
{
    private static final ViewServiceClient securityOfficer = new ViewServiceClient(ViewServiceDescription.SECURITY_OFFICER);

    private static final String SECURITY_PROVIDER = "org.odpi.openmetadata.metadatasecurity.accessconnector.OpenMetadataAccessSecurityProvider";
    private static final String SECRETS_PROVIDER  = "org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.YAMLSecretsStoreProvider";
    private static final String COLLECTION_NAME   = "viewServicesFvtUserDirectory";
    private static final Path   USER_DIRECTORY    = Path.of("build", "view-services-fvt-data", "security-lists.omsecrets").toAbsolutePath();

    private static final String MEMBER        = "fvtmember";
    private static final String CURATORS      = "fvt-curators";
    private static final String ADMINISTRATOR = "fvt-administrator";

    private static RuntimeManagerFvtSupport.CataloguedResource platform = null;


    /**
     * Give the platform a security connector and catalogue the platform.
     *
     * @throws Exception problem setting up the platform
     */
    @BeforeAll
    static void securePlatform() throws Exception
    {
        platform = RuntimeManagerFvtSupport.catalogPlatform("security-lists-platform", "Security lists FVT platform");

        writeUserDirectory();

        getPlatformClient().setPlatformSecurityConnection(getSecurityConnection());
    }


    /**
     * Take the security connector away so that it does not affect the other tests.
     *
     * @throws Exception problem restoring the platform
     */
    @AfterAll
    static void restorePlatform() throws Exception
    {
        try
        {
            getPlatformClient().clearPlatformSecurityConnection();
        }
        finally
        {
            RuntimeManagerFvtSupport.delete(platform);
            Files.deleteIfExists(USER_DIRECTORY);
        }
    }


    /**
     * A user is added to a group and a role, one at a time, then removed from each.  A repeated request changes
     * nothing, and the rest of the account is left alone.
     */
    @Test
    void addAndRemoveUser()
    {
        assertMemberOf(List.of(), List.of());

        for (int i = 0; i < 2; i++)
        {
            securityOfficer.call(securityListPath(MEMBER, CURATORS, "add"), null);
            assertMemberOf(List.of(CURATORS), List.of());
        }

        securityOfficer.call(securityListPath(MEMBER, ADMINISTRATOR, "add"), null);
        assertMemberOf(List.of(CURATORS), List.of(ADMINISTRATOR));

        for (int i = 0; i < 2; i++)
        {
            securityOfficer.call(securityListPath(MEMBER, CURATORS, "remove"), null);
            assertMemberOf(List.of(), List.of(ADMINISTRATOR));
        }

        securityOfficer.call(securityListPath(MEMBER, ADMINISTRATOR, "remove"), null);
        assertMemberOf(List.of(), List.of());
    }


    /**
     * An unknown security list or user is refused and the user directory is unchanged.
     *
     * @throws IOException problem reading the user directory
     */
    @Test
    void unknownListOrUserIsRefused() throws IOException
    {
        String before = Files.readString(USER_DIRECTORY);

        JsonNode unknownList = securityOfficer.postForFailure(securityListPath(MEMBER, "fvt-no-such-list", "add"), null);

        assertEquals(400, unknownList.path("relatedHTTPCode").asInt(), "unexpected refusal: " + unknownList);

        JsonNode unknownUser = securityOfficer.postForFailure(securityListPath("fvtnobody", CURATORS, "add"), null);

        assertEquals(403, unknownUser.path("relatedHTTPCode").asInt(), "unexpected refusal: " + unknownUser);

        unknownList = securityOfficer.postForFailure(securityListPath(MEMBER, "fvt-no-such-list", "remove"), null);

        assertEquals(400, unknownList.path("relatedHTTPCode").asInt(), "unexpected refusal: " + unknownList);

        assertEquals(before, Files.readString(USER_DIRECTORY), "a refused request changed the user directory");
    }


    private static String securityListPath(String accountUserId,
                                           String securityListName,
                                           String action)
    {
        return "/platforms/" + platform.assetGUID() + "/user-accounts/" + accountUserId + "/security-lists/" + securityListName + "/" + action;
    }


    /**
     * Check the user's groups and roles, and that the rest of their account is as it was created.
     */
    private static void assertMemberOf(List<String> securityGroups,
                                       List<String> securityRoles)
    {
        JsonNode response = new RestTemplate().getForObject(OMAGPlatformExtension.getPlatformURLRoot() + "/servers/" + OMAGPlatformExtension.VIEW_SERVER_NAME +
                                                                    "/api/open-metadata/security-officer/platforms/" + platform.assetGUID() + "/user-accounts/" + MEMBER,
                                                            JsonNode.class);

        assertNotNull(response, "no response to the request for the user account");
        assertEquals(200, response.path("relatedHTTPCode").asInt(), "the user account was not returned: " + response);

        JsonNode userAccount = response.path("userAccount");

        assertEquals("Member Morgan", userAccount.path("userName").asText(), "unexpected account: " + response);
        assertEquals(securityGroups, values(userAccount.path("securityGroups")), "unexpected groups: " + response);
        assertEquals(securityRoles, values(userAccount.path("securityRoles")), "unexpected roles: " + response);
    }


    private static List<String> values(JsonNode array)
    {
        List<String> values = new ArrayList<>();

        array.forEach(value -> values.add(value.asText()));

        return values;
    }


    /**
     * Write a user directory in which this suite's user is an operator of the platform.
     *
     * @throws IOException problem writing the file
     */
    private static void writeUserDirectory() throws IOException
    {
        Files.createDirectories(USER_DIRECTORY.getParent());
        Files.writeString(USER_DIRECTORY, """
                secretsCollections:
                  %s:
                    refreshTimeInterval: 0
                    namedLists:
                      %s:
                        listTypeName: SecurityGroup
                      %s:
                        listTypeName: SecurityRole
                    users:
                      %s:
                        userAccountStatus: AVAILABLE
                        userAccountType: EMPLOYEE
                        userName: View Services FVT
                        securityRoles:
                          - fvt-operator
                      %s:
                        userAccountStatus: AVAILABLE
                        userAccountType: EMPLOYEE
                        userName: Member Morgan
                    securityAccessControls:
                      platform-services:
                        controlDisplayName: Platform Services
                        controlTypeName: ServiceAccessControl
                        associatedSecurityList:
                          DEFAULT:
                            - fvt-operator
                      server-operations:
                        controlDisplayName: Server Operations
                        controlTypeName: ServiceAccessControl
                        associatedSecurityList:
                          DEFAULT:
                            - fvt-operator
                """.formatted(COLLECTION_NAME, CURATORS, ADMINISTRATOR, OMAGPlatformExtension.USER_ID, MEMBER));
    }


    private static Connection getSecurityConnection()
    {
        Endpoint endpoint = new Endpoint();

        endpoint.setNetworkAddress(USER_DIRECTORY.toString());

        Connection secretsConnection = new Connection();

        secretsConnection.setEndpoint(endpoint);
        secretsConnection.setConnectorType(getConnectorType(SECRETS_PROVIDER));
        secretsConnection.setConfigurationProperties(Map.of(SecretsStoreConfigurationProperty.SECRETS_COLLECTION_NAME.getName(), COLLECTION_NAME));

        EmbeddedConnection embeddedConnection = new EmbeddedConnection();

        embeddedConnection.setDisplayName(SecretsStorePurpose.USER_DIRECTORY.getName());
        embeddedConnection.setEmbeddedConnection(secretsConnection);

        VirtualConnection securityConnection = new VirtualConnection();

        securityConnection.setDisplayName("Security lists FVT platform security connection");
        securityConnection.setConnectorType(getConnectorType(SECURITY_PROVIDER));
        securityConnection.setEmbeddedConnections(List.of(embeddedConnection));

        return securityConnection;
    }


    private static ConnectorType getConnectorType(String connectorProviderClassName)
    {
        ConnectorType connectorType = new ConnectorType();

        connectorType.setConnectorProviderClassName(connectorProviderClassName);

        return connectorType;
    }


    private static PlatformServicesClient getPlatformClient() throws Exception
    {
        return new PlatformServicesClient("view-services-fvt Platform",
                                          OMAGPlatformExtension.getPlatformURLRoot(),
                                          null,
                                          null,
                                          null,
                                          OMAGPlatformExtension.USER_ID,
                                          null);
    }
}
