/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.secretsstore.yaml;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.ffdc.YAMLErrorCode;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStoreConfigurationProperty;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

/**
 * A caller changes a user's account by retrieving it with getUser, changing it, and saving it with saveUser.
 * The account it gets back has no secrets when it comes through the API, and includes the roles and groups that
 * the user inherits through nested lists.  Saving it must not lose the user's password, must not turn inherited
 * memberships into direct ones, and must be able to remove a membership.  Deleting a user must remove them from
 * the named lists so that a new account with the same userId starts with nothing.
 */
public class UserAccountRoundTripTest
{
    private static final String COLLECTION = "userDirectory";
    private static final String USER       = "alice";
    private static final String CURATORS   = "curators";
    private static final String ALL_STAFF  = "all-staff";
    private static final String ADMIN      = "re-admin";
    private static final String NEW_GROUP  = "engineering";
    private static final String DATA_TEAM  = "data-team";
    private static final String RESEARCH   = "research";
    private static final String COMPANY    = "whole-company";

    private Path file;


    /**
     * alice is directly in curators and has the re-admin role.  curators is nested in all-staff, so alice
     * inherits all-staff.  data-team is nested in research, which is nested in whole-company; alice is in
     * none of them.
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
               "      " + DATA_TEAM + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_GROUP.typeName + "\n" +
               "      " + RESEARCH + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_GROUP.typeName + "\n" +
               "        listMembers:\n" +
               "          - " + DATA_TEAM + "\n" +
               "      " + COMPANY + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_GROUP.typeName + "\n" +
               "        listMembers:\n" +
               "          - " + RESEARCH + "\n" +
               "      " + ADMIN + ":\n" +
               "        listTypeName: " + OpenMetadataType.SECURITY_ROLE.typeName + "\n" +
               "        userMembers:\n" +
               "          - " + USER + "\n" +
               "    users:\n" +
               "      " + USER + ":\n" +
               "        userAccountStatus: AVAILABLE\n" +
               "        userAccountType: EMPLOYEE\n" +
               "        userName: Alice Anderson\n" +
               "        secrets:\n" +
               "          encryptedPassword: hashed-password\n";
    }


    @BeforeMethod
    public void createFile() throws Exception
    {
        file = Files.createTempFile("user-account-round-trip", ".omsecrets");
        Files.writeString(file, secretsFile());
    }


    @AfterMethod
    public void deleteFile() throws Exception
    {
        assertTrue(file.toFile().setWritable(true), "the test secrets file could not be made writable again");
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


    /**
     * The account as a caller gets it through the API: the secrets are blanked.
     */
    private UserAccount accountFromAPI(YAMLSecretsStoreConnector connector) throws Exception
    {
        UserAccount userAccount = new UserAccount(connector.getUser(USER));

        userAccount.setSecrets(null);

        return userAccount;
    }


    @Test
    public void testGetReturnsDirectAndInheritedMemberships() throws Exception
    {
        UserAccount userAccount = startedConnector().getUser(USER);

        assertEquals(userAccount.getSecurityGroups(), List.of(ALL_STAFF, CURATORS));
        assertEquals(userAccount.getSecurityRoles(), List.of(ADMIN));
    }


    @Test
    public void testUnchangedRoundTripKeepsPasswordAndInheritance() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();

        connector.saveUser(USER, this.accountFromAPI(connector));

        UserAccount stored = savedCollection().getUsers().get(USER);

        assertEquals(stored.getSecrets(), Map.of("encryptedPassword", "hashed-password"), "the password was lost");
        assertNull(stored.getSecurityGroups(), "groups were copied into the stored account");
        assertNull(stored.getSecurityRoles(), "roles were copied into the stored account");
        assertFalse(userMembers(ALL_STAFF).contains(USER), "the inherited group was made a direct membership");

        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS));
    }


    @Test
    public void testEmptySecretsRemoveThePassword() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecrets(Map.of());

        connector.saveUser(USER, userAccount);

        assertTrue(savedCollection().getUsers().get(USER).getSecrets().isEmpty());
    }


    @Test
    public void testAddGroupIsADirectMembership() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);
        List<String>              groups      = new ArrayList<>(userAccount.getSecurityGroups());

        groups.add(NEW_GROUP);
        userAccount.setSecurityGroups(groups);

        connector.saveUser(USER, userAccount);

        assertTrue(userMembers(NEW_GROUP).contains(USER));
        assertFalse(userMembers(ALL_STAFF).contains(USER));
        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS, NEW_GROUP));
    }


    @Test
    public void testRemoveDirectGroupAndItsInheritedParent() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(List.of());

        connector.saveUser(USER, userAccount);

        assertFalse(userMembers(CURATORS).contains(USER), "alice is still a member of " + CURATORS);
        assertTrue(userMembers(CURATORS).contains("bob"), "another member of " + CURATORS + " was removed");
        assertNull(startedConnector().getUser(USER).getSecurityGroups());
        assertEquals(startedConnector().getUser(USER).getSecurityRoles(), List.of(ADMIN), "the roles changed");
    }


    @Test
    public void testRemoveRole() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityRoles(List.of());

        connector.saveUser(USER, userAccount);

        assertFalse(userMembers(ADMIN).contains(USER));
        assertNull(startedConnector().getUser(USER).getSecurityRoles());
    }


    @Test
    public void testRemovingAnInheritedGroupIsRejectedAndNothingChanges() throws Exception
    {
        String before = Files.readString(file);

        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(List.of(CURATORS));
        userAccount.setUserName("Changed");

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class, () -> connector.saveUser(USER, userAccount));

        assertEquals(error.getReportedHTTPCode(), 400);
        assertEquals(error.getReportedErrorMessageId(), YAMLErrorCode.UNACHIEVABLE_LIST_MEMBERSHIP.getMessageDefinition().getMessageId());
        assertEquals(Files.readString(file), before, "the secrets file was changed");
        assertEquals(connector.getUser(USER).getUserName(), "Alice Anderson", "the cached account was changed");
    }


    /**
     * Adding a group that is nested inside other groups means sending the outer groups too, since they are
     * part of what getUser returns.  Only the inner group becomes a direct membership: the outer ones come
     * through the nesting, so removing the inner group later removes them all.
     */
    @Test
    public void testAddNestedGroupWithItsOuterGroupsIsOneDirectMembership() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);
        List<String>              groups      = new ArrayList<>(userAccount.getSecurityGroups());

        groups.addAll(List.of(DATA_TEAM, RESEARCH, COMPANY));
        userAccount.setSecurityGroups(groups);

        connector.saveUser(USER, userAccount);

        assertTrue(userMembers(DATA_TEAM).contains(USER), "the inner group was not added");
        assertFalse(userMembers(RESEARCH).contains(USER), "the outer group was made a direct membership");
        assertFalse(userMembers(COMPANY).contains(USER), "the outermost group was made a direct membership");
        assertNull(savedCollection().getUsers().get(USER).getSecurityGroups(), "groups were copied into the stored account");
        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS, DATA_TEAM, RESEARCH, COMPANY));

        /*
         * Removing the inner group removes the outer ones with it.
         */
        YAMLSecretsStoreConnector nextConnector = startedConnector();
        UserAccount               nextAccount   = this.accountFromAPI(nextConnector);

        nextAccount.setSecurityGroups(List.of(ALL_STAFF, CURATORS));
        nextConnector.saveUser(USER, nextAccount);

        assertFalse(userMembers(DATA_TEAM).contains(USER), "the inner group was not removed");
        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS));
    }


    /**
     * The groups are processed in any order: the outer group listed first must still not become direct.
     */
    @Test
    public void testOuterGroupListedFirstIsStillNotDirect() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(List.of(COMPANY, RESEARCH, ALL_STAFF, CURATORS, DATA_TEAM));

        connector.saveUser(USER, userAccount);

        assertEquals(this.directGroups(), List.of(CURATORS, DATA_TEAM));
    }


    /**
     * An outer group requested without its inner group is a direct membership, and the groups it is nested in
     * are not.
     */
    @Test
    public void testOuterGroupOnItsOwnIsDirect() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(List.of(ALL_STAFF, CURATORS, RESEARCH, COMPANY));

        connector.saveUser(USER, userAccount);

        assertEquals(this.directGroups(), List.of(CURATORS, RESEARCH));
        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS, RESEARCH, COMPANY));
    }


    /**
     * Sending the inner group without its outer groups asks for fewer groups than the user would have, so it
     * is rejected and nothing changes.
     */
    @Test
    public void testNestedGroupWithoutItsOuterGroupsIsRejected() throws Exception
    {
        String before = Files.readString(file);

        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(List.of(ALL_STAFF, CURATORS, DATA_TEAM));

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class, () -> connector.saveUser(USER, userAccount));

        assertEquals(error.getReportedErrorMessageId(), YAMLErrorCode.UNACHIEVABLE_LIST_MEMBERSHIP.getMessageDefinition().getMessageId());
        assertEquals(Files.readString(file), before, "the secrets file was changed");
    }


    /**
     * A security role named as a group can never be achieved.  It is rejected rather than retried.
     */
    @Test(timeOut = 10000)
    public void testRoleRequestedAsAGroupIsRejected() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(List.of(ALL_STAFF, CURATORS, ADMIN));

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class, () -> connector.saveUser(USER, userAccount));

        assertEquals(error.getReportedErrorMessageId(), YAMLErrorCode.UNACHIEVABLE_LIST_MEMBERSHIP.getMessageDefinition().getMessageId());
    }


    /**
     * Return the security groups that name the user directly in the saved file, in name order.
     */
    private List<String> directGroups() throws Exception
    {
        List<String> results = new ArrayList<>();

        for (Map.Entry<String, NamedList> entry : savedCollection().getNamedLists().entrySet())
        {
            NamedList namedList = entry.getValue();

            if ((OpenMetadataType.SECURITY_GROUP.typeName.equals(namedList.getListTypeName())) &&
                    (namedList.getUserMembers() != null) && (namedList.getUserMembers().contains(USER)))
            {
                results.add(entry.getKey());
            }
        }

        results.sort(null);

        return results;
    }


    @Test
    public void testNullMembershipsAreUnchanged() throws Exception
    {
        YAMLSecretsStoreConnector connector   = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        userAccount.setSecurityGroups(null);
        userAccount.setSecurityRoles(null);

        connector.saveUser(USER, userAccount);

        assertEquals(startedConnector().getUser(USER).getSecurityGroups(), List.of(ALL_STAFF, CURATORS));
        assertEquals(startedConnector().getUser(USER).getSecurityRoles(), List.of(ADMIN));
    }


    @Test
    public void testRecreatedUserDoesNotInheritOldMemberships() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();

        connector.deleteUser(USER);

        assertFalse(userMembers(CURATORS).contains(USER));
        assertFalse(userMembers(ADMIN).contains(USER));
        assertTrue(userMembers(CURATORS).contains("bob"));

        UserAccount newAccount = new UserAccount();
        newAccount.setUserName("A different Alice");

        connector.saveUser(USER, newAccount);

        UserAccount readBack = startedConnector().getUser(USER);

        assertNull(readBack.getSecurityRoles(), "the new account has the old account's roles");
        assertNull(readBack.getSecurityGroups(), "the new account has the old account's groups");
    }


    @Test
    public void testFailedWriteIsReported() throws Exception
    {
        YAMLSecretsStoreConnector connector = startedConnector();
        UserAccount               userAccount = this.accountFromAPI(connector);

        assertTrue(file.toFile().setWritable(false));

        ConnectorCheckedException error = expectThrows(ConnectorCheckedException.class, () -> connector.saveUser(USER, userAccount));

        assertEquals(error.getReportedErrorMessageId(), YAMLErrorCode.SECRETS_FILE_NOT_SAVED.getMessageDefinition().getMessageId());
    }
}
