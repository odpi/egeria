/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.secretsstore.yaml;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.ffdc.YAMLErrorCode;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStoreConfigurationProperty;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.OCFErrorCode;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.odpi.openmetadata.frameworks.connectors.properties.users.NamedList;
import org.odpi.openmetadata.frameworks.connectors.properties.users.SecretsCollection;
import org.odpi.openmetadata.frameworks.connectors.properties.users.SecretsStore;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccount;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

/**
 * addUserToNamedList and removeUserFromNamedList change one membership and leave the rest of the user's
 * account - including their password - as it is.
 */
public class NamedListMemberUpdateTest
{
    private static final String COLLECTION = "userDirectory";
    private static final String USER       = "alice";
    private static final String CURATORS   = "curators";
    private static final String ALL_STAFF  = "all-staff";
    private static final String ADMIN      = "re-admin";
    private static final String LEGACY     = "legacy-group";

    private Path file;


    /**
     * alice is directly in curators, which is nested in all-staff.  Her account also names legacy-group
     * directly (the older way of recording a group).  re-admin is a role she does not have.
     */
    private static String secretsFile()
    {
        return "secretsCollections:\n" +
               "  " + COLLECTION + ":\n" +
               "    refreshTimeInterval: 60\n" +
               "    namedLists:\n" +
               "      " + CURATORS + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_GROUP.typeName + "\n" +
               "        userMembers:\n" +
               "          - " + USER + "\n" +
               "          - bob\n" +
               "      " + ALL_STAFF + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_GROUP.typeName + "\n" +
               "        listMembers:\n" +
               "          - " + CURATORS + "\n" +
               "      " + ADMIN + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_ROLE.typeName + "\n" +
               "    users:\n" +
               "      " + USER + ":\n" +
               "        userAccountStatus: AVAILABLE\n" +
               "        userAccountType: EMPLOYEE\n" +
               "        userName: Alice Anderson\n" +
               "        securityGroups:\n" +
               "          - " + LEGACY + "\n" +
               "        secrets:\n" +
               "          encryptedPassword: hashed-password\n";
    }


    @BeforeMethod
    public void createFile() throws Exception
    {
        file = Files.createTempFile("named-list-member-update", ".omsecrets");
        Files.writeString(file, secretsFile());
    }


    @AfterMethod
    public void deleteFile() throws Exception
    {
        Files.deleteIfExists(file);
    }


    private YAMLSecretsStoreConnector startedConnector() throws Exception
    {
        Endpoint endpoint = new Endpoint();
        endpoint.setNetworkAddress(file.toString());

        Connection connection = new Connection();
        connection.setEndpoint(endpoint);
        connection.setConfigurationProperties(Map.of(SecretsStoreConfigurationProperty.SECRETS_COLLECTION_NAME.getName(), COLLECTION));

        YAMLSecretsStoreConnector connector = new YAMLSecretsStoreConnector();

        connector.initialize("test", connection);
        connector.start();

        return connector;
    }


    private SecretsCollection savedCollection() throws Exception
    {
        SecretsStore secretsStore = new ObjectMapper(new YAMLFactory()).readValue(file.toFile(), SecretsStore.class);

        return secretsStore.getSecretsCollections().get(COLLECTION);
    }


    private List<String> userMembers(String listName) throws Exception
    {
        NamedList namedList = savedCollection().getNamedLists().get(listName);

        return (namedList == null || namedList.getUserMembers() == null) ? List.of() : namedList.getUserMembers();
    }


    private void assertAccountUnchanged() throws Exception
    {
        UserAccount stored = savedCollection().getUsers().get(USER);

        assertEquals(stored.getSecrets(), Map.of("encryptedPassword", "hashed-password"), "the password changed");
        assertEquals(stored.getUserName(), "Alice Anderson");
    }


    @Test
    public void testAddRole() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();

        connector.getUser(USER);
        connector.addUserToNamedList(USER, ADMIN);

        assertTrue(userMembers(ADMIN).contains(USER));
        assertAccountUnchanged();
        assertEquals(connector.getUser(USER).getSecurityRoles(), List.of(ADMIN), "the cached account was not refreshed");
    }


    @Test
    public void testAddIsIdempotent() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();

        connector.addUserToNamedList(USER, CURATORS);

        assertEquals(userMembers(CURATORS), List.of(USER, "bob"));
    }


    @Test
    public void testAddToUndefinedListIsRejected() throws Exception
    {
        String before = Files.readString(file);

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class,
                                                       () -> startedConnector().addUserToNamedList(USER, "no-such-list"));

        assertEquals(error.getReportedErrorMessageId(), OCFErrorCode.UNKNOWN_NAMED_LIST.getMessageDefinition().getMessageId());
        assertEquals(Files.readString(file), before);
    }


    @Test
    public void testRemoveDirectMembership() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();

        connector.getUser(USER);
        connector.removeUserFromNamedList(USER, CURATORS);

        assertEquals(userMembers(CURATORS), List.of("bob"));
        assertAccountUnchanged();
        assertEquals(connector.getUser(USER).getSecurityGroups(), List.of(LEGACY), "the cached account was not refreshed");
    }


    @Test
    public void testRemoveAccountValue() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();

        connector.removeUserFromNamedList(USER, LEGACY);

        assertNull(savedCollection().getUsers().get(USER).getSecurityGroups());
        assertAccountUnchanged();
        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS));
    }


    @Test
    public void testRemoveInheritedMembershipIsRejected() throws Exception
    {
        String before = Files.readString(file);

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class,
                                                       () -> startedConnector().removeUserFromNamedList(USER, ALL_STAFF));

        assertEquals(error.getReportedHTTPCode(), 400);
        assertEquals(error.getReportedErrorMessageId(), YAMLErrorCode.INHERITED_LIST_MEMBERSHIP.getMessageDefinition().getMessageId());
        assertTrue(error.getMessage().contains(CURATORS), "the message does not name the nested list");
        assertEquals(Files.readString(file), before);
    }


    @Test
    public void testRemoveWhenNotAMemberChangesNothing() throws Exception
    {
        String before = Files.readString(file);

        startedConnector().removeUserFromNamedList(USER, ADMIN);

        assertEquals(Files.readString(file), before);
    }


    @Test
    public void testRemoveFromUndefinedListIsRejected() throws Exception
    {
        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class,
                                                       () -> startedConnector().removeUserFromNamedList(USER, "no-such-list"));

        assertEquals(error.getReportedErrorMessageId(), OCFErrorCode.UNKNOWN_NAMED_LIST.getMessageDefinition().getMessageId());
    }


    @Test
    public void testRemoveUserWithoutAccount() throws Exception
    {
        startedConnector().removeUserFromNamedList("bob", CURATORS);

        assertFalse(userMembers(CURATORS).contains("bob"));
    }
}
