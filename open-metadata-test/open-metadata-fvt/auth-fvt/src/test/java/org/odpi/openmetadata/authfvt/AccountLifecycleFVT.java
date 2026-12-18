/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.authfvt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AccountLifecycleFVT covers creating and removing user accounts through the platform security API, and
 * - the part that matters - whether an account created that way can actually log on afterwards.
 * <br><br>
 * Account management and logon are separate pieces of the platform that meet only in the user directory,
 * so testing them together is what catches a change that leaves one writing accounts the other cannot
 * read.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class AccountLifecycleFVT
{
    private static final String ADMIN_USER = "fvtactive";
    private static final String PASSWORD   = "fvtsecret";

    private static final String ACCOUNTS_PATH = "/open-metadata/platform-services/server-platform/security/user-accounts";

    /*
     * Named lists from the user directory: fvtmember and fvtroundtrip are direct members of CURATORS, which is
     * nested in ALL_STAFF.  Nobody starts with RE_ADMIN.
     */
    private static final String CURATORS  = "fvt-curators";
    private static final String ALL_STAFF = "fvt-all-staff";
    private static final String RE_ADMIN  = "fvt-re-admin";
    private static final String DATA_TEAM = "fvt-data-team";


    /**
     * Create an account, log on as it, then delete it and check it can no longer log on.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void createdAccountCanLogOnAndDeletedAccountCannot() throws Exception
    {
        final String newUser     = "fvtcreated";
        final String newPassword = "fvtcreatedsecret";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);

        try
        {
            // Before it exists, it obviously cannot log on - established up front so that the assertion
            // after the delete is meaningful rather than something that was always true.
            HttpResponse<String> beforeCreate = AuthFvtTestSupport.requestToken(newUser, newPassword, null);

            assertNotEquals(200, beforeCreate.statusCode(),
                            "An account that has not been created yet should not be able to log on");

            String requestBody = """
                    {
                      "userAccount" : {
                        "userId" : "%s",
                        "userName" : "Created Casey",
                        "userAccountStatus" : "AVAILABLE",
                        "userAccountType" : "EMPLOYEE",
                        "secrets" : { "clearPassword" : "%s" }
                      }
                    }""".formatted(newUser, newPassword);

            HttpResponse<String> create = AuthFvtTestSupport.post(ACCOUNTS_PATH, adminToken, requestBody);

            assertTrue(create.statusCode() < 400,
                       "Creating a user account should succeed, but returned " + create.statusCode() +
                               " with body: " + create.body());

            assertNotNull(AuthFvtTestSupport.readStoredSecrets(newUser),
                          "The new account should have been written to the user directory");

            // The point of the test: an account created through the API can log on.
            HttpResponse<String> logon = AuthFvtTestSupport.requestToken(newUser, newPassword, null);

            assertEquals(200, logon.statusCode(),
                         "An account created through the platform security API should be able to log on.  Body: " +
                                 logon.body());

            HttpResponse<String> delete = AuthFvtTestSupport.delete(ACCOUNTS_PATH + "/" + newUser, adminToken);

            assertTrue(delete.statusCode() < 400,
                       "Deleting a user account should succeed, but returned " + delete.statusCode() +
                               " with body: " + delete.body());

            assertNull(AuthFvtTestSupport.readStoredSecrets(newUser),
                       "The deleted account should no longer be in the user directory");

            HttpResponse<String> afterDelete = AuthFvtTestSupport.requestToken(newUser, newPassword, null);

            assertNotEquals(200, afterDelete.statusCode(),
                            "A deleted account should no longer be able to log on");
        }
        finally
        {
            // Best-effort cleanup, in case an assertion above failed part way through.
            try
            {
                AuthFvtTestSupport.delete(ACCOUNTS_PATH + "/" + newUser, adminToken);
            }
            catch (Exception ignored)
            {
                // nothing further can be done
            }
        }
    }


    /**
     * An account created with an expired status should have to set a password before it can log on, the
     * same as one that started that way in the directory.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void createdAccountHonoursItsAccountStatus() throws Exception
    {
        final String newUser     = "fvtcreatedexpired";
        final String password    = "fvtcreatedsecret";
        final String newPassword = "fvtcreatedchanged";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);

        try
        {
            String requestBody = """
                    {
                      "userAccount" : {
                        "userId" : "%s",
                        "userName" : "Created Expired Cassie",
                        "userAccountStatus" : "CREDENTIALS_EXPIRED",
                        "userAccountType" : "EMPLOYEE",
                        "secrets" : { "clearPassword" : "%s" }
                      }
                    }""".formatted(newUser, password);

            HttpResponse<String> create = AuthFvtTestSupport.post(ACCOUNTS_PATH, adminToken, requestBody);

            assertTrue(create.statusCode() < 400,
                       "Creating a user account should succeed, but returned " + create.statusCode() +
                               " with body: " + create.body());

            assertEquals("CREDENTIALS_EXPIRED", AuthFvtTestSupport.readStoredAccountStatus(newUser),
                         "The account should have been stored with the status it was created with");

            HttpResponse<String> plainLogon = AuthFvtTestSupport.requestToken(newUser, password, null);

            assertNotEquals(200, plainLogon.statusCode(),
                            "An account created with expired credentials should not log on without setting a password");

            HttpResponse<String> changingLogon = AuthFvtTestSupport.requestToken(newUser, password, newPassword);

            assertEquals(200, changingLogon.statusCode(),
                         "Setting a password should let the new account log on.  Body: " + changingLogon.body());
        }
        finally
        {
            try
            {
                AuthFvtTestSupport.delete(ACCOUNTS_PATH + "/" + newUser, adminToken);
            }
            catch (Exception ignored)
            {
                // nothing further can be done
            }
        }
    }


    /**
     * Account management must itself be protected.  Creating a user without a token would be a way to
     * grant yourself access to everything else.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void accountManagementRequiresAToken() throws Exception
    {
        String requestBody = """
                {
                  "userAccount" : {
                    "userId" : "fvtunauthorised",
                    "userName" : "Should Not Exist",
                    "userAccountStatus" : "AVAILABLE",
                    "userAccountType" : "EMPLOYEE",
                    "secrets" : { "clearPassword" : "nope" }
                  }
                }""";

        HttpResponse<String> create = AuthFvtTestSupport.post(ACCOUNTS_PATH, null, requestBody);

        assertEquals(401, create.statusCode(),
                     "Creating a user account without a token must be rejected.  Body: " + create.body());

        assertNull(AuthFvtTestSupport.readStoredSecrets("fvtunauthorised"),
                   "A rejected account creation must not write anything to the user directory");
    }


    /**
     * The way a caller changes one part of an account: get it, change it, set it.  The account that comes back
     * from the get has no secrets and includes the groups the user inherits through nested lists.  Setting it
     * back must keep the user's password, must not turn the inherited group into a direct membership, and
     * must make the new role a direct membership.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void getChangeSetKeepsPasswordAndInheritance() throws Exception
    {
        final String user = "fvtroundtrip";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);

        HttpResponse<String> get = AuthFvtTestSupport.get(ACCOUNTS_PATH + "/" + user, adminToken);

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(get), "Retrieving the account should succeed.  Body: " + get.body());

        ObjectNode userAccount = (ObjectNode) AuthFvtTestSupport.parse(get.body()).path("userAccount");

        assertEquals(List.of(ALL_STAFF, CURATORS), textValues(userAccount.path("securityGroups")),
                     "The account should include the inherited group as well as the direct one");
        assertTrue(userAccount.path("secrets").isMissingNode() || userAccount.path("secrets").isNull(),
                   "The secrets should not be returned through the API");

        ArrayNode roles = userAccount.putArray("securityRoles");
        roles.add(RE_ADMIN);

        ObjectNode requestBody = userAccount.objectNode();
        requestBody.set("userAccount", userAccount);

        HttpResponse<String> set = AuthFvtTestSupport.post(ACCOUNTS_PATH, adminToken, requestBody.toString());

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(set), "Setting the account back should succeed.  Body: " + set.body());

        HttpResponse<String> logon = AuthFvtTestSupport.requestToken(user, PASSWORD, null);

        assertEquals(200, logon.statusCode(),
                     "The user should still be able to log on with their password after get, change, set.  Body: " + logon.body());

        assertTrue(AuthFvtTestSupport.readNamedListUserMembers(RE_ADMIN).contains(user),
                   "The new role should be stored as a direct membership of its list");
        assertFalse(AuthFvtTestSupport.readNamedListUserMembers(ALL_STAFF).contains(user),
                    "The inherited group should not have been made a direct membership");
        assertTrue(AuthFvtTestSupport.readStoredSecurityGroups(user).isEmpty(),
                   "The groups should not have been copied into the stored account");

        JsonNode readBack = AuthFvtTestSupport.parse(AuthFvtTestSupport.get(ACCOUNTS_PATH + "/" + user, adminToken).body()).path("userAccount");

        assertEquals(List.of(ALL_STAFF, CURATORS), textValues(readBack.path("securityGroups")));
        assertEquals(List.of(RE_ADMIN), textValues(readBack.path("securityRoles")));
    }


    /**
     * Add a group that is nested inside other groups through get, change, set.  The outer groups have to be
     * sent too, because they are part of the account the user is read back with, but only the inner group
     * becomes a direct membership.  So setting the groups back to none takes the user out of all of them.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void setNestedGroupWithItsOuterGroupsAddsOneDirectMembership() throws Exception
    {
        final String user = "fvtnested";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);

        assertTrue(this.getAccountValues(user, "securityGroups", adminToken).isEmpty());

        HttpResponse<String> add = this.setSecurityGroups(user, List.of(DATA_TEAM, CURATORS, ALL_STAFF), adminToken);

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(add), "Setting the nested group should succeed.  Body: " + add.body());
        assertTrue(AuthFvtTestSupport.readNamedListUserMembers(DATA_TEAM).contains(user),
                   "The inner group should be stored as a direct membership");
        assertFalse(AuthFvtTestSupport.readNamedListUserMembers(CURATORS).contains(user),
                    "The outer group should not have been made a direct membership");
        assertFalse(AuthFvtTestSupport.readNamedListUserMembers(ALL_STAFF).contains(user),
                    "The outermost group should not have been made a direct membership");
        assertEquals(List.of(ALL_STAFF, CURATORS, DATA_TEAM), this.getAccountValues(user, "securityGroups", adminToken));

        HttpResponse<String> remove = this.setSecurityGroups(user, List.of(), adminToken);

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(remove), "Removing the groups should succeed.  Body: " + remove.body());
        assertFalse(AuthFvtTestSupport.readNamedListUserMembers(DATA_TEAM).contains(user));
        assertTrue(this.getAccountValues(user, "securityGroups", adminToken).isEmpty(),
                   "Removing the inner group should leave the user in none of the groups");

        HttpResponse<String> logon = AuthFvtTestSupport.requestToken(user, PASSWORD, null);

        assertEquals(200, logon.statusCode(), "The user should still be able to log on with their password.  Body: " + logon.body());
    }


    /**
     * Retrieve an account through the API, replace its security groups and set it back.
     *
     * @param user account user id
     * @param groups groups the user should have, including those gained through nested groups
     * @param adminToken token of a platform operator
     * @return response to the set request
     * @throws Exception the request failed
     */
    private HttpResponse<String> setSecurityGroups(String       user,
                                                   List<String> groups,
                                                   String       adminToken) throws Exception
    {
        HttpResponse<String> get = AuthFvtTestSupport.get(ACCOUNTS_PATH + "/" + user, adminToken);

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(get), "Retrieving the account should succeed.  Body: " + get.body());

        ObjectNode userAccount = (ObjectNode) AuthFvtTestSupport.parse(get.body()).path("userAccount");
        ArrayNode  groupArray  = userAccount.putArray("securityGroups");

        for (String group : groups)
        {
            groupArray.add(group);
        }

        ObjectNode requestBody = userAccount.objectNode();
        requestBody.set("userAccount", userAccount);

        return AuthFvtTestSupport.post(ACCOUNTS_PATH, adminToken, requestBody.toString());
    }


    /**
     * Add one user to one security list, then remove them, through the dedicated calls.  The rest of the
     * account - in particular the password - is untouched.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void addAndRemoveOneSecurityList() throws Exception
    {
        final String user = "fvtmember";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);

        HttpResponse<String> add = AuthFvtTestSupport.post(securityListPath(user, RE_ADMIN, "add"), adminToken, "{}");

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(add), "Adding the user to the list should succeed.  Body: " + add.body());
        assertTrue(AuthFvtTestSupport.readNamedListUserMembers(RE_ADMIN).contains(user));
        assertEquals(List.of(RE_ADMIN), this.getAccountValues(user, "securityRoles", adminToken));

        HttpResponse<String> remove = AuthFvtTestSupport.post(securityListPath(user, RE_ADMIN, "remove"), adminToken, "{}");

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(remove), "Removing the user from the list should succeed.  Body: " + remove.body());
        assertFalse(AuthFvtTestSupport.readNamedListUserMembers(RE_ADMIN).contains(user));
        assertTrue(this.getAccountValues(user, "securityRoles", adminToken).isEmpty());

        HttpResponse<String> removeDirectGroup = AuthFvtTestSupport.post(securityListPath(user, CURATORS, "remove"), adminToken, "{}");

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(removeDirectGroup), "Body: " + removeDirectGroup.body());
        assertTrue(this.getAccountValues(user, "securityGroups", adminToken).isEmpty(),
                   "Removing the direct group should also remove the group inherited through it");
        assertTrue(AuthFvtTestSupport.readNamedListUserMembers(CURATORS).contains("fvtroundtrip"),
                   "The other members of the list should be left alone");

        HttpResponse<String> logon = AuthFvtTestSupport.requestToken(user, PASSWORD, null);

        assertEquals(200, logon.statusCode(), "The user should still be able to log on with their password.  Body: " + logon.body());
    }


    /**
     * A membership the user only has through a nested list cannot be removed directly: the request is refused
     * as a bad request and the user directory is unchanged.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void removingAnInheritedMembershipIsRefused() throws Exception
    {
        final String user = "fvtroundtrip";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);
        String before     = AuthFvtTestSupport.readUserDirectory();

        HttpResponse<String> remove = AuthFvtTestSupport.post(securityListPath(user, ALL_STAFF, "remove"), adminToken, "{}");

        assertEquals(400, AuthFvtTestSupport.reportedHTTPCode(remove), "Body: " + remove.body());
        assertEquals("YAML-SECRETS-STORE-CONNECTOR-400-002", AuthFvtTestSupport.reportedErrorMessageId(remove));
        assertEquals(before, AuthFvtTestSupport.readUserDirectory(), "A refused request must not change the user directory");
    }


    /**
     * A list that is not defined is refused, so a mistyped name does not quietly create a new group.  An
     * unknown user cannot be added to a list.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void unknownListOrUserIsRefused() throws Exception
    {
        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);
        String before     = AuthFvtTestSupport.readUserDirectory();

        HttpResponse<String> unknownList = AuthFvtTestSupport.post(securityListPath("fvtmember", "fvt-no-such-list", "add"), adminToken, "{}");

        assertEquals(400, AuthFvtTestSupport.reportedHTTPCode(unknownList), "Body: " + unknownList.body());
        assertEquals("OCF-CONNECTOR-400-015", AuthFvtTestSupport.reportedErrorMessageId(unknownList));

        HttpResponse<String> unknownUser = AuthFvtTestSupport.post(securityListPath("fvtnobody", RE_ADMIN, "add"), adminToken, "{}");

        assertEquals(403, AuthFvtTestSupport.reportedHTTPCode(unknownUser), "Body: " + unknownUser.body());
        assertEquals("OPEN-METADATA-SECURITY-403-017", AuthFvtTestSupport.reportedErrorMessageId(unknownUser));

        assertEquals(before, AuthFvtTestSupport.readUserDirectory(), "A refused request must not change the user directory");
    }


    /**
     * Changing a membership is account management, so it must need a token.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void securityListChangeRequiresAToken() throws Exception
    {
        HttpResponse<String> add = AuthFvtTestSupport.post(securityListPath("fvtmember", RE_ADMIN, "add"), null, "{}");

        assertEquals(401, add.statusCode(), "Changing a membership without a token must be rejected.  Body: " + add.body());
        assertFalse(AuthFvtTestSupport.readNamedListUserMembers(RE_ADMIN).contains("fvtmember"));
    }


    /**
     * Deleting a user removes them from the named lists, so a new account created later with the same userId
     * does not pick up the old account's roles - which would hand an admin role to whoever reuses the name.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void recreatedAccountDoesNotInheritOldRoles() throws Exception
    {
        final String user = "fvtrecreated";

        String adminToken = AuthFvtTestSupport.logon(ADMIN_USER, PASSWORD);

        String requestBody = """
                {
                  "userAccount" : {
                    "userId" : "%s",
                    "userName" : "Recreated Riley",
                    "userAccountStatus" : "AVAILABLE",
                    "userAccountType" : "EMPLOYEE",
                    "secrets" : { "clearPassword" : "%s" }
                  }
                }""".formatted(user, PASSWORD);

        try
        {
            assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(AuthFvtTestSupport.post(ACCOUNTS_PATH, adminToken, requestBody)));
            assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(AuthFvtTestSupport.post(securityListPath(user, RE_ADMIN, "add"), adminToken, "{}")));
            assertEquals(List.of(RE_ADMIN), this.getAccountValues(user, "securityRoles", adminToken));

            assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(AuthFvtTestSupport.delete(ACCOUNTS_PATH + "/" + user, adminToken)));
            assertFalse(AuthFvtTestSupport.readNamedListUserMembers(RE_ADMIN).contains(user),
                        "Deleting the account should remove the user from the named lists");

            assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(AuthFvtTestSupport.post(ACCOUNTS_PATH, adminToken, requestBody)));
            assertTrue(this.getAccountValues(user, "securityRoles", adminToken).isEmpty(),
                       "A new account with the same userId must not have the old account's roles");
        }
        finally
        {
            try
            {
                AuthFvtTestSupport.delete(ACCOUNTS_PATH + "/" + user, adminToken);
            }
            catch (Exception ignored)
            {
                // nothing further can be done
            }
        }
    }


    /**
     * Return the path of a security list membership request.
     *
     * @param user account user id
     * @param listName security list name
     * @param action add or remove
     * @return path below the platform url root
     */
    private static String securityListPath(String user,
                                           String listName,
                                           String action)
    {
        return ACCOUNTS_PATH + "/" + user + "/security-lists/" + listName + "/" + action;
    }


    /**
     * Retrieve a user's account through the API and return one of its list properties.
     *
     * @param user account user id
     * @param propertyName securityRoles or securityGroups
     * @param adminToken token of a platform operator
     * @return values, sorted, empty if there are none
     * @throws Exception the request failed
     */
    private List<String> getAccountValues(String user,
                                          String propertyName,
                                          String adminToken) throws Exception
    {
        HttpResponse<String> get = AuthFvtTestSupport.get(ACCOUNTS_PATH + "/" + user, adminToken);

        assertEquals(200, AuthFvtTestSupport.reportedHTTPCode(get), "Retrieving the account should succeed.  Body: " + get.body());

        return textValues(AuthFvtTestSupport.parse(get.body()).path("userAccount").path(propertyName));
    }


    /**
     * Return the text values of a JSON array, sorted.
     *
     * @param array JSON array (or a missing node)
     * @return values
     */
    private static List<String> textValues(JsonNode array)
    {
        List<String> results = new ArrayList<>();

        for (JsonNode value : array)
        {
            results.add(value.asText());
        }

        results.sort(null);

        return results;
    }
}
