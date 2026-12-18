/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.secretsstore.yaml;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.ffdc.YAMLAuditCode;
import org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.ffdc.YAMLErrorCode;
import org.odpi.openmetadata.frameworks.connectors.properties.users.*;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStoreCollectionProperty;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.OCFErrorCode;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * YAMLSecretsStoreConnector retrieves secrets from a YAML File
 */
public class YAMLSecretsStoreConnector extends SecretsStoreConnector
{
    private static final ObjectMapper yamlObjectMapper = new ObjectMapper(new YAMLFactory());
    private static final ObjectMapper jsonObjectMapper = new ObjectMapper();

    protected File                               secretsStoreFile         = null;
    protected SecretsStore                       secretsStore             = null;
    protected Map<String, UserAccount>           userAccountMap           = new HashMap<>();
    protected Map<String, SecurityAccessControl> securityAccessControlMap = new HashMap<>();


    /**
     * Call made by the ConnectorProvider to initialize the Connector with the base services.
     *
     * @param connectorInstanceId unique id for the connector instance   useful for messages etc
     * @param connectionDetails   POJO for the configuration used to create the connector
     * @throws ConnectorCheckedException  a problem within the connector.
     */
    @Override
    public void initialize(String     connectorInstanceId,
                           Connection connectionDetails) throws ConnectorCheckedException
    {
        super.initialize(connectorInstanceId, connectionDetails);
    }


    /**
     * Indicates that the connector is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        /*
         * All handled by SecretsStoreConnector
         */
        super.start();
    }


    /**
     * Retrieve the refresh time from the secrets store.
     *
     * @return how long the secrets can be cached - 0 means indefinitely
     */
    @Override
    public long   getRefreshTimeInterval()
    {
        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                return secretsCollection.getRefreshTimeInterval();
            }
        }

        return 0L;
    }


    /**
     * Retrieve a secret from the secrets store.
     *
     * @param secretName name of the secret.
     * @return secret
     * @throws ConnectorCheckedException problem with the store
     */
    @Override
    public String getSecret(String secretName) throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        if ((secretsStore != null) && (secretsCollectionName != null))
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                /*
                 * Return the secret if found in the collection
                 */
                if ((secretsCollection.getSecrets() != null) && (secretsCollection.getSecrets().get(secretName) != null))
                {
                    return secretsCollection.getSecrets().get(secretName);
                }

                /*
                 * A token is requested - is there a token API to use?
                 */
                if (SecretsStoreCollectionProperty.TOKEN.getName().equals(secretName))
                {
                    if (secretsCollection.getTokenAPI() != null)
                    {
                        /*
                         * It is possible to request the token through the API
                         */
                        String token = this.getToken(secretsCollection.getTokenAPI());

                        if (token != null)
                        {
                            /*
                             * Save the token for next call.  It will be removed when the secrets store refreshes.
                             */
                            Map<String,String> secrets = secretsCollection.getSecrets();

                            if (secrets == null)
                            {
                                secrets = new HashMap<>();
                            }

                            secrets.put(SecretsStoreCollectionProperty.TOKEN.getName(), token);

                            secretsCollection.setSecrets(secrets);

                            return token;
                        }
                    }
                }
            }
        }

        /*
         * Unable to resolve secret
         */
        return null;
    }


    /**
     * Look up a particular named list in the collection.
     *
     * @param listName name of a list
     * @return corresponding named list or null
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public NamedList getNamedList(String listName) throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if ((secretsCollection != null) && (secretsCollection.getNamedLists() != null))
            {
                return secretsCollection.getNamedLists().get(listName);
            }
        }

        return null;
    }


    /**
     * Return all the known named lists in this collection
     *
     * @return map of named lists in this collection
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public Map<String, NamedList> getNamedLists() throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                return secretsCollection.getNamedLists();
            }
        }

        return null;
    }


    /**
     * Look up a particular named security access control in the collection.
     *
     * @param controlName name of the control
     * @return corresponding named control or null
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public SecurityAccessControl getSecurityAccessControl(String controlName) throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        if (securityAccessControlMap.containsKey(controlName))
        {
            return securityAccessControlMap.get(controlName);
        }

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if ((secretsCollection != null) && (secretsCollection.getSecurityAccessControls() != null))
            {
                return populateSecurityAccessControl(controlName, secretsCollection.getSecurityAccessControls().get(controlName), secretsCollection.getNamedLists());
            }
        }

        return null;
    }


    /**
     * Return all the security access controls in the collection, with their named lists resolved.
     *
     * @return map of control name to control (empty if there are none)
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public Map<String, SecurityAccessControl> getSecurityAccessControls() throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        Map<String, SecurityAccessControl> results = new HashMap<>();

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if ((secretsCollection != null) && (secretsCollection.getSecurityAccessControls() != null))
            {
                for (String controlName : secretsCollection.getSecurityAccessControls().keySet())
                {
                    SecurityAccessControl securityAccessControl = this.getSecurityAccessControl(controlName);

                    if (securityAccessControl != null)
                    {
                        results.put(controlName, securityAccessControl);
                    }
                }
            }
        }

        return results;
    }


    /**
     * Save the requested security access control in the secrets collection.
     *
     * @param controlName           controlName for the lookup
     * @param securityAccessControl associated control details
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public void saveSecurityAccessControl(String                controlName,
                                          SecurityAccessControl securityAccessControl) throws ConnectorCheckedException
    {
        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                /*
                 * Ensure addition information from a subclass is not included
                 */
                SecurityAccessControl newSecurityAccessControl = new SecurityAccessControl(securityAccessControl);

                /*
                 * Set up the new control ...
                 */
                secretsCollection.getSecurityAccessControls().put(controlName, newSecurityAccessControl);

                saveSecrets();

                /*
                 * Refresh the user cache.
                 */
                populateSecurityAccessControl(controlName, newSecurityAccessControl, secretsCollection.getNamedLists());
            }
        }
    }


    /**
     * Delete the requested security access control stored in the secrets collection.
     *
     * @param controlName control for the lookup
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public void deleteSecurityAccessControl(String controlName) throws ConnectorCheckedException
    {
        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                secretsCollection.getSecurityAccessControls().remove(controlName);
                saveSecrets();
                securityAccessControlMap.remove(controlName);
            }
        }
    }


    /**
     * Populate the security access control details with the linked named lists.  The result is cached before
     * returning to speed this process for future requests.  This is important
     * because some access secuirty controls are used on many requests.
     *
     * @param controlName           name of the security access control
     * @param securityAccessControl security access control details
     * @param securityLists         security lists
     * @return populated security access control details
     */
    private SecurityAccessControl populateSecurityAccessControl(String                 controlName,
                                                                SecurityAccessControl  securityAccessControl,
                                                                Map<String, NamedList> securityLists)
    {
        if (securityAccessControl != null)
        {
            SecurityAccessControl newSecurityAccessControl = new SecurityAccessControl(securityAccessControl);

            if ((securityLists != null) && (newSecurityAccessControl.getAssociatedSecurityList() != null))
            {
                Map<String, List<String>> associatedSecurityList = new HashMap<>();

                for (String operation : newSecurityAccessControl.getAssociatedSecurityList().keySet())
                {
                    if (newSecurityAccessControl.getAssociatedSecurityList().get(operation) != null)
                    {
                        List<String> permissionList = new ArrayList<>(newSecurityAccessControl.getAssociatedSecurityList().get(operation));

                        for (String permission : newSecurityAccessControl.getAssociatedSecurityList().get(operation))
                        {
                            if (securityLists.containsKey(permission))
                            {
                                NamedList namedList = securityLists.get(permission);

                                if (namedList != null)
                                {
                                    if (namedList.getListMembers() != null)
                                    {
                                        permissionList.addAll(namedList.getListMembers());

                                        for (String nestedPermission : namedList.getListMembers())
                                        {
                                            permissionList.addAll(getNestedPermissions(nestedPermission, securityLists));
                                        }
                                    }

                                    if (namedList.getUserMembers() != null)
                                    {
                                        permissionList.addAll(namedList.getUserMembers());
                                    }
                                }
                            }
                        }

                        associatedSecurityList.put(operation, permissionList);
                    }
                }

                newSecurityAccessControl.setAssociatedSecurityList(associatedSecurityList);
            }

            securityAccessControlMap.put(controlName, newSecurityAccessControl);
            return newSecurityAccessControl;
        }

        return null;
    }


    /**
     * Return all the known security access controls in this collection.
     *
     * @param permissionName name of control
     * @param securityLists defined lists
     * @return set of members
     */
    private Set<String> getNestedPermissions(String                 permissionName,
                                             Map<String, NamedList> securityLists)
    {
        List<String> nestedPermissions = new ArrayList<>();

        NamedList namedList = securityLists.get(permissionName);
        if (namedList != null)
        {
            if (namedList.getListMembers() != null)
            {
                nestedPermissions.addAll(namedList.getListMembers());

                for (String nestedPermission : namedList.getListMembers())
                {
                    nestedPermissions.addAll(getNestedPermissions(nestedPermission, securityLists));
                }
            }
        }

        return new HashSet<>(nestedPermissions);
    }


    /**
     * Retrieve the requested user definitions stored in the secrets collection.
     *
     * @param userId userId for the lookup
     * @return associated user details or null
     * @throws ConnectorCheckedException problem with the store
     */
    @Override
    public UserAccount getUser(String userId) throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        /*
         * If the user is already in the cache, return it.
         */
        if (userAccountMap.containsKey(userId))
        {
            return userAccountMap.get(userId);
        }

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            UserAccount userAccount = this.getStoredUserAccount(secretsCollection, userId);

            if (userAccount != null)
            {
                return populateUserAccount(userId, userAccount, secretsCollection.getNamedLists());
            }
        }

        /*
         * Unable to resolve user.  Refresh the secrets and try again because this may be a new user.
         */
        refreshSecrets();

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            UserAccount userAccount = this.getStoredUserAccount(secretsCollection, userId);

            if (userAccount != null)
            {
                return populateUserAccount(userId, userAccount, secretsCollection.getNamedLists());
            }
        }

        return null;
    }


    /**
     * Populate the user account with the security lists that the user is a member of.
     *
     * @param userId calling user
     * @param userAccount user account to populate
     * @param securityLists security lists
     * @return populated user account
     */
    private UserAccount populateUserAccount(String                 userId,
                                            UserAccount            userAccount,
                                            Map<String, NamedList> securityLists)
    {
        if (userAccount != null)
        {
            UserAccount newUserAccount = new UserAccount(userAccount);

            if (securityLists != null)
            {
                newUserAccount.setSecurityRoles(toList(getEffectiveLists(userId,
                                                                         userAccount.getSecurityRoles(),
                                                                         OpenMetadataType.SECURITY_ROLE.typeName,
                                                                         securityLists)));
                newUserAccount.setSecurityGroups(toList(getEffectiveLists(userId,
                                                                          userAccount.getSecurityGroups(),
                                                                          OpenMetadataType.SECURITY_GROUP.typeName,
                                                                          securityLists)));
            }

            userAccountMap.put(userId, newUserAccount);
            return newUserAccount;
        }

        return null;
    }


    /**
     * Return the security roles (or groups) that a user has.  This is the values set up explicitly in the user's
     * account, plus the lists of the requested type that name the user directly, plus the lists of the
     * requested type that contain (at any depth) a list that names the user directly.
     *
     * @param userId user
     * @param accountValues values explicitly set up in the user's account
     * @param listTypeName type of list - security role or security group
     * @param securityLists full set of named lists
     * @return set of list names
     */
    private Set<String> getEffectiveLists(String                 userId,
                                          List<String>           accountValues,
                                          String                 listTypeName,
                                          Map<String, NamedList> securityLists)
    {
        Set<String> results = new HashSet<>();

        /*
         * Save any values that are explicitly set up in the user account.
         */
        if (accountValues != null)
        {
            for (String accountValue : accountValues)
            {
                if (accountValue != null)
                {
                    results.add(accountValue);
                }
            }
        }

        if (securityLists != null)
        {
            /*
             * Add the lists the user is directly named in, and the lists they are connected to through a parent list.
             */
            Set<String> memberLists = getDirectLists(userId, securityLists);
            Set<String> allLists    = new HashSet<>(memberLists);

            allLists.addAll(addParentLists(memberLists, securityLists));

            for (String listName : allLists)
            {
                NamedList namedList = securityLists.get(listName);

                if ((namedList != null) && (listTypeName.equals(namedList.getListTypeName())))
                {
                    results.add(listName);
                }
            }
        }

        return results;
    }


    /**
     * Locate all the lists that the user is directly named in.
     *
     * @param userId user
     * @param securityLists full set of named lists
     * @return set of list names
     */
    private Set<String> getDirectLists(String                 userId,
                                       Map<String, NamedList> securityLists)
    {
        Set<String> memberLists = new HashSet<>();

        if (securityLists != null)
        {
            for (String listName : securityLists.keySet())
            {
                NamedList namedList = securityLists.get(listName);

                if ((listName != null) && (namedList != null) &&
                        (namedList.getUserMembers() != null) && (namedList.getUserMembers().contains(userId)))
                {
                    memberLists.add(listName);
                }
            }
        }

        return memberLists;
    }


    /**
     * Convert a set of names to the list form used in the user account.
     *
     * @param names set of names
     * @return list, or null if the set is empty
     */
    private List<String> toList(Set<String> names)
    {
        if ((names == null) || (names.isEmpty()))
        {
            return null;
        }

        List<String> results = new ArrayList<>(names);
        Collections.sort(results);

        return results;
    }


    /**
     * Navigate up the list hierarchy to find all lists.
     *
     * @param currentParentSecurityLists current list of parents
     * @param securityLists full set of named lists
     * @return set of grandparent lists
     */
    private Set<String> addParentLists(Set<String>            currentParentSecurityLists,
                                       Map<String, NamedList> securityLists)
    {
        Set<String> grandParentLists = new HashSet<>();

        /*
         * For each of the current parent groups, find the groups
         */
        for (String currentParentListName : currentParentSecurityLists)
        {
            for (String listName : securityLists.keySet())
            {
                NamedList namedList = securityLists.get(listName);

                if ((namedList != null) &&
                        (namedList.getListMembers() != null) &&
                        (namedList.getListMembers().contains(currentParentListName)))
                {
                    grandParentLists.add(listName);

                    /*
                     * Iterate to find great-grand parent.
                     */
                    HashSet<String> greatGrandParentGroups = new HashSet<>();
                    greatGrandParentGroups.add(listName);

                    grandParentLists.addAll(addParentLists(greatGrandParentGroups, securityLists));
                }
            }
        }

        return grandParentLists;
    }


    /**
     * Save the requested user definitions in the secrets collection.
     * <p>
     * The account passed is typically one that was retrieved with getUser, changed, and passed back.  So:
     * <ul>
     *     <li>Secrets that are null mean "unchanged": the stored secrets (such as the password) are kept.
     *     Supply an empty map to remove them.</li>
     *     <li>Security roles (and groups) that are null mean "unchanged".  Otherwise, they are the complete
     *     list the user should have, in the form that getUser returns it - that is, including the roles and
     *     groups the user gains through nested lists.  A name that is new is added as a direct membership of
     *     the named list, unless the user gains it through another requested name (because that list is nested
     *     inside it); a name that is missing has its direct membership (or account value) removed.
     *     Memberships the user gains through nested lists are left as they are: they are not copied into the
     *     account or made direct.</li>
     * </ul>
     * If the requested roles or groups cannot be achieved this way - for example a role that is inherited is
     * missing from the request - the account is not changed and an exception is thrown.
     *
     * @param userId      userId for the lookup
     * @param userAccount associated user details
     * @throws ConnectorCheckedException a problem with the connector, or the requested roles or groups
     *                                   cannot be saved (HTTP code 400)
     */
    @Override
    public void saveUser(String      userId,
                         UserAccount userAccount) throws ConnectorCheckedException
    {
        final String methodName = "saveUser";

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                UserAccount storedUserAccount = this.getStoredUserAccount(secretsCollection, userId);

                /*
                 * Ensure properties from a subtype are not included
                 */
                UserAccount newUserAccount = new UserAccount(userAccount);

                /*
                 * The secrets are blanked out when an account is returned through the API.  An account that comes
                 * back without secrets keeps the ones that are stored, so the user does not lose their password.
                 */
                if ((userAccount.getSecrets() == null) && (storedUserAccount != null))
                {
                    newUserAccount.setSecrets(storedUserAccount.getSecrets());
                }

                /*
                 * The named lists are changed on a copy, so nothing is changed if the request is rejected.
                 * The current memberships are all worked out before any change is made.
                 */
                Map<String, NamedList> namedLists = new HashMap<>();

                if (secretsCollection.getNamedLists() != null)
                {
                    for (String listName : secretsCollection.getNamedLists().keySet())
                    {
                        namedLists.put(listName, new NamedList(secretsCollection.getNamedLists().get(listName)));
                    }
                }

                List<String> storedRoles  = (storedUserAccount == null) ? null : storedUserAccount.getSecurityRoles();
                List<String> storedGroups = (storedUserAccount == null) ? null : storedUserAccount.getSecurityGroups();

                Set<String> currentRoles  = getEffectiveLists(userId, storedRoles, OpenMetadataType.SECURITY_ROLE.typeName, namedLists);
                Set<String> currentGroups = getEffectiveLists(userId, storedGroups, OpenMetadataType.SECURITY_GROUP.typeName, namedLists);

                newUserAccount.setSecurityRoles(this.updateMemberships(userId,
                                                                       storedRoles,
                                                                       currentRoles,
                                                                       userAccount.getSecurityRoles(),
                                                                       OpenMetadataType.SECURITY_ROLE.typeName,
                                                                       namedLists));
                newUserAccount.setSecurityGroups(this.updateMemberships(userId,
                                                                        storedGroups,
                                                                        currentGroups,
                                                                        userAccount.getSecurityGroups(),
                                                                        OpenMetadataType.SECURITY_GROUP.typeName,
                                                                        namedLists));

                /*
                 * Check that the user will be read back with the roles and groups that were requested.
                 */
                this.validateMemberships(userId, "securityRoles", newUserAccount.getSecurityRoles(), userAccount.getSecurityRoles(),
                                         OpenMetadataType.SECURITY_ROLE.typeName, namedLists, methodName);
                this.validateMemberships(userId, "securityGroups", newUserAccount.getSecurityGroups(), userAccount.getSecurityGroups(),
                                         OpenMetadataType.SECURITY_GROUP.typeName, namedLists, methodName);

                /*
                 * Set up the user account and its memberships ...
                 */
                Map<String, UserAccount> users = secretsCollection.getUsers();

                if (users == null)
                {
                    users = new HashMap<>();
                }

                users.put(userId, newUserAccount);
                secretsCollection.setUsers(users);
                secretsCollection.setNamedLists(namedLists);

                saveSecrets();

                /*
                 * Refresh the user cache.
                 */
                populateUserAccount(userId, newUserAccount, namedLists);
            }
        }
    }


    /**
     * Change the user's direct memberships of one type of list (security roles or security groups) to match a
     * request.
     *
     * @param userId user
     * @param storedValues values explicitly set up in the stored account
     * @param currentValues roles (or groups) the user has now, including inherited ones
     * @param requestedValues roles (or groups) requested - null means unchanged
     * @param listTypeName type of list
     * @param namedLists named lists to update
     * @return the values to store explicitly in the account
     */
    private List<String> updateMemberships(String                 userId,
                                           List<String>           storedValues,
                                           Set<String>            currentValues,
                                           List<String>           requestedValues,
                                           String                 listTypeName,
                                           Map<String, NamedList> namedLists)
    {
        if (requestedValues == null)
        {
            /*
             * No change requested.
             */
            return storedValues;
        }

        Set<String> requested = new HashSet<>();

        for (String requestedValue : requestedValues)
        {
            if (requestedValue != null)
            {
                requested.add(requestedValue);
            }
        }

        /*
         * Remove the direct memberships that are no longer wanted.  An inherited membership is not touched; it is
         * detected by validateMemberships.
         */
        for (String currentValue : currentValues)
        {
            if (! requested.contains(currentValue))
            {
                removeDirectMembership(userId, currentValue, namedLists);
            }
        }

        /*
         * Values explicitly set up in the account are kept only while they are still requested.
         */
        Set<String> accountValues = new HashSet<>();

        if (storedValues != null)
        {
            for (String storedValue : storedValues)
            {
                if ((storedValue != null) && (requested.contains(storedValue)))
                {
                    accountValues.add(storedValue);
                }
            }
        }

        List<String> keptAccountValues = toList(accountValues);

        /*
         * Add direct memberships for the requested values that the user does not yet have.  A value the user
         * will gain through another requested value (because that list is nested inside it) is not added
         * directly; otherwise removing the inner list later would leave the user in the outer one.
         */
        Set<String> added   = new HashSet<>();
        Set<String> missing = this.getMissingValues(userId, keptAccountValues, requested, listTypeName, namedLists);

        while (! missing.isEmpty())
        {
            String listName = this.getInnermostValue(missing, namedLists);

            addDirectMembership(userId, listName, listTypeName, namedLists);
            added.add(listName);

            /*
             * A value that is still missing after it was added is a list of another type.  It is not added
             * again: validateMemberships rejects the request.
             */
            missing = this.getMissingValues(userId, keptAccountValues, requested, listTypeName, namedLists);
            missing.removeAll(added);
        }

        return keptAccountValues;
    }


    /**
     * Return the requested values that the user does not have with the current named lists.
     *
     * @param userId user
     * @param accountValues values to store explicitly in the account
     * @param requested requested values
     * @param listTypeName type of list
     * @param namedLists named lists, as changed so far
     * @return requested values the user does not have
     */
    private Set<String> getMissingValues(String                 userId,
                                         List<String>           accountValues,
                                         Set<String>            requested,
                                         String                 listTypeName,
                                         Map<String, NamedList> namedLists)
    {
        Set<String> missing = new TreeSet<>(requested);

        missing.removeAll(getEffectiveLists(userId, accountValues, listTypeName, namedLists));

        return missing;
    }


    /**
     * Choose the missing value to add as a direct membership next: one that is not an outer list of another
     * missing value, since adding the inner list brings in the outer one.  If every value is an outer list of
     * another (the lists are nested in a loop), the first one is chosen.
     *
     * @param missing requested values the user does not have, in name order
     * @param namedLists named lists, as changed so far
     * @return name of the list to add the user to
     */
    private String getInnermostValue(Set<String>            missing,
                                     Map<String, NamedList> namedLists)
    {
        Set<String> outerLists = new HashSet<>();

        for (String missingValue : missing)
        {
            outerLists.addAll(addParentLists(Set.of(missingValue), namedLists));
        }

        for (String missingValue : missing)
        {
            if (! outerLists.contains(missingValue))
            {
                return missingValue;
            }
        }

        return missing.iterator().next();
    }


    /**
     * Check that the user will be read back with the roles (or groups) that were requested.
     *
     * @param userId user
     * @param propertyName name of the property being checked
     * @param accountValues values to store explicitly in the account
     * @param requestedValues requested values - null means unchanged
     * @param listTypeName type of list
     * @param namedLists updated named lists
     * @param methodName calling method
     * @throws ConnectorCheckedException the request cannot be achieved
     */
    private void validateMemberships(String                 userId,
                                     String                 propertyName,
                                     List<String>           accountValues,
                                     List<String>           requestedValues,
                                     String                 listTypeName,
                                     Map<String, NamedList> namedLists,
                                     String                 methodName) throws ConnectorCheckedException
    {
        if (requestedValues != null)
        {
            Set<String> requested = new HashSet<>();

            for (String requestedValue : requestedValues)
            {
                if (requestedValue != null)
                {
                    requested.add(requestedValue);
                }
            }

            Set<String> result = getEffectiveLists(userId, accountValues, listTypeName, namedLists);

            if (! result.equals(requested))
            {
                throw new ConnectorCheckedException(YAMLErrorCode.UNACHIEVABLE_LIST_MEMBERSHIP.getMessageDefinition(userId,
                                                                                                                  propertyName,
                                                                                                                  String.valueOf(toList(result)),
                                                                                                                  String.valueOf(toList(requested))),
                                                    this.getClass().getName(),
                                                    methodName);
            }
        }
    }


    /**
     * Add the user as a direct member of one of the named lists, creating the list if it does not exist.
     *
     * @param userId            requesting user
     * @param listName          name of the list to update
     * @param listTypeName      type of list
     * @param namedLists        named lists to update
     */
    private void addDirectMembership(String                 userId,
                                    String                 listName,
                                    String                 listTypeName,
                                    Map<String, NamedList> namedLists)
    {
        NamedList namedList = namedLists.get(listName);

        if (namedList != null)
        {
            /*
             * Build a new member list rather than adding to the one held in the bean.  That list may be immutable,
             * or shared with a copy of this named list taken elsewhere.
             */
            List<String> userMembers = new ArrayList<>();

            if (namedList.getUserMembers() != null)
            {
                userMembers.addAll(namedList.getUserMembers());
            }

            if (! userMembers.contains(userId))
            {
                userMembers.add(userId);
                namedList.setUserMembers(userMembers);
            }
        }
        else
        {
            List<String> userMembers = new ArrayList<>();
            userMembers.add(userId);

            namedList = new NamedList();
            namedList.setListTypeName(listTypeName);
            namedList.setUserMembers(userMembers);
            namedLists.put(listName, namedList);
        }
    }


    /**
     * Remove the user's direct membership of one of the named lists, if they have one.
     *
     * @param userId     user
     * @param listName   name of the list to update
     * @param namedLists named lists to update
     */
    private void removeDirectMembership(String                 userId,
                                         String                 listName,
                                         Map<String, NamedList> namedLists)
    {
        NamedList namedList = namedLists.get(listName);

        if ((namedList != null) && (namedList.getUserMembers() != null) && (namedList.getUserMembers().contains(userId)))
        {
            List<String> userMembers = new ArrayList<>(namedList.getUserMembers());

            userMembers.removeIf(userId::equals);

            namedList.setUserMembers(userMembers.isEmpty() ? null : userMembers);
        }
    }


    /**
     * Add a user as a direct member of a named list (a security role or group), leaving the rest of their
     * account unchanged.  Nothing changes if the user is already a direct member.
     *
     * @param userId user to add
     * @param listName name of a named list defined in the secrets collection
     * @throws ConnectorCheckedException the named list is not defined, or the secrets file could not be saved
     */
    @Override
    public void addUserToNamedList(String userId,
                                   String listName) throws ConnectorCheckedException
    {
        final String methodName = "addUserToNamedList";

        SecretsCollection secretsCollection = this.getSecretsCollection();
        NamedList         namedList         = this.getDefinedNamedList(secretsCollection, userId, listName, methodName);

        if ((namedList.getUserMembers() != null) && (namedList.getUserMembers().contains(userId)))
        {
            return;
        }

        Map<String, NamedList> namedLists = this.copyNamedLists(secretsCollection);

        addDirectMembership(userId, listName, namedList.getListTypeName(), namedLists);

        secretsCollection.setNamedLists(namedLists);
        saveSecrets();

        /*
         * The user's cached account is rebuilt from the updated lists on its next retrieval.
         */
        userAccountMap.remove(userId);
    }


    /**
     * Remove a user's membership of a named list (a security role or group), leaving the rest of their
     * account unchanged.  Both a direct membership of the list and a value naming the list in the user's
     * account are removed.  Nothing changes if the user is not a member.  A membership that the user only
     * has because the list contains another list they belong to cannot be removed this way.
     *
     * @param userId user to remove
     * @param listName name of a named list
     * @throws ConnectorCheckedException the named list is not defined, the membership is inherited, or the
     *                                   secrets file could not be saved
     */
    @Override
    public void removeUserFromNamedList(String userId,
                                        String listName) throws ConnectorCheckedException
    {
        final String methodName = "removeUserFromNamedList";

        SecretsCollection secretsCollection = this.getSecretsCollection();

        UserAccount storedUserAccount = this.getStoredUserAccount(secretsCollection, userId);

        boolean inAccount = (storedUserAccount != null) &&
                (((storedUserAccount.getSecurityRoles() != null) && (storedUserAccount.getSecurityRoles().contains(listName))) ||
                 ((storedUserAccount.getSecurityGroups() != null) && (storedUserAccount.getSecurityGroups().contains(listName))));

        NamedList namedList = null;

        if (! inAccount)
        {
            /*
             * The list must be defined, unless it is named in the user's account (where any name is allowed).
             */
            namedList = this.getDefinedNamedList(secretsCollection, userId, listName, methodName);
        }
        else if (secretsCollection.getNamedLists() != null)
        {
            namedList = secretsCollection.getNamedLists().get(listName);
        }

        /*
         * Make the change on copies, so nothing changes if it is rejected.
         */
        Map<String, NamedList> namedLists = this.copyNamedLists(secretsCollection);
        boolean                changed    = false;

        if ((namedList != null) && (namedList.getUserMembers() != null) && (namedList.getUserMembers().contains(userId)))
        {
            removeDirectMembership(userId, listName, namedLists);
            changed = true;
        }

        UserAccount newUserAccount = storedUserAccount;

        if (inAccount)
        {
            newUserAccount = new UserAccount(storedUserAccount);
            newUserAccount.setSecurityRoles(this.withoutValue(storedUserAccount.getSecurityRoles(), listName));
            newUserAccount.setSecurityGroups(this.withoutValue(storedUserAccount.getSecurityGroups(), listName));
            changed = true;
        }

        /*
         * Check the user is not still a member through a nested list.
         */
        Set<String> throughLists = new TreeSet<>();

        for (String directList : getDirectLists(userId, namedLists))
        {
            if (addParentLists(Set.of(directList), namedLists).contains(listName))
            {
                throughLists.add(directList);
            }
        }

        if (! throughLists.isEmpty())
        {
            throw new ConnectorCheckedException(YAMLErrorCode.INHERITED_LIST_MEMBERSHIP.getMessageDefinition(userId,
                                                                                                            listName,
                                                                                                            String.valueOf(new ArrayList<>(throughLists))),
                                                this.getClass().getName(),
                                                methodName);
        }

        if (changed)
        {
            if (inAccount)
            {
                Map<String, UserAccount> users = secretsCollection.getUsers();

                users.put(userId, newUserAccount);
                secretsCollection.setUsers(users);
            }

            secretsCollection.setNamedLists(namedLists);
            saveSecrets();

            userAccountMap.remove(userId);
        }
    }


    /**
     * Return the account stored for a user in a secrets collection, without its named list memberships.
     *
     * @param secretsCollection collection to look in (may be null)
     * @param userId user to look for
     * @return stored account or null if the user has no account
     */
    private UserAccount getStoredUserAccount(SecretsCollection secretsCollection,
                                             String            userId)
    {
        if (secretsCollection != null)
        {
            Map<String, UserAccount> users = secretsCollection.getUsers();

            if (users != null)
            {
                return users.get(userId);
            }
        }

        return null;
    }


    /**
     * Return the configured secrets collection, if it exists.
     *
     * @return secrets collection or null
     */
    private SecretsCollection getSecretsCollection()
    {
        if ((secretsStore != null) && (secretsStore.getSecretsCollections() != null))
        {
            return secretsStore.getSecretsCollections().get(secretsCollectionName);
        }

        return null;
    }


    /**
     * Return the named list, or throw an exception if it is not defined.
     *
     * @param secretsCollection secrets collection
     * @param userId user named on the request
     * @param listName name of the list
     * @param methodName calling method
     * @return named list
     * @throws ConnectorCheckedException the named list is not defined
     */
    private NamedList getDefinedNamedList(SecretsCollection secretsCollection,
                                          String            userId,
                                          String            listName,
                                          String            methodName) throws ConnectorCheckedException
    {
        if ((secretsCollection != null) && (secretsCollection.getNamedLists() != null) && (listName != null))
        {
            NamedList namedList = secretsCollection.getNamedLists().get(listName);

            if (namedList != null)
            {
                return namedList;
            }
        }

        throw new ConnectorCheckedException(OCFErrorCode.UNKNOWN_NAMED_LIST.getMessageDefinition(listName,
                                                                                               secretsCollectionName,
                                                                                               this.getClass().getName(),
                                                                                               methodName,
                                                                                               userId),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * Return a copy of the named lists of the secrets collection that can be changed without affecting it.
     *
     * @param secretsCollection secrets collection
     * @return copy of the named lists
     */
    private Map<String, NamedList> copyNamedLists(SecretsCollection secretsCollection)
    {
        Map<String, NamedList> namedLists = new HashMap<>();

        if ((secretsCollection != null) && (secretsCollection.getNamedLists() != null))
        {
            for (String listName : secretsCollection.getNamedLists().keySet())
            {
                namedLists.put(listName, new NamedList(secretsCollection.getNamedLists().get(listName)));
            }
        }

        return namedLists;
    }


    /**
     * Return a copy of a list of values without the named value.
     *
     * @param values values
     * @param value value to remove
     * @return new list, or null if it is empty
     */
    private List<String> withoutValue(List<String> values,
                                      String       value)
    {
        if (values == null)
        {
            return null;
        }

        List<String> results = new ArrayList<>(values);

        results.removeIf(value::equals);

        return results.isEmpty() ? null : results;
    }


    /**
     * Delete the requested user definitions stored in the secrets collection.  The user is also removed from
     * every named list, so a new account created later with the same userId does not pick up the old account's
     * roles and groups.
     *
     * @param userId userId for the lookup
     * @throws ConnectorCheckedException a problem with the connector
     */
    @Override
    public void deleteUser(String userId) throws ConnectorCheckedException
    {
        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                Map<String, UserAccount> users = secretsCollection.getUsers();

                if (users != null)
                {
                    users.remove(userId);
                    secretsCollection.setUsers(users);
                }

                if (secretsCollection.getNamedLists() != null)
                {
                    Map<String, NamedList> namedLists = new HashMap<>();

                    for (String listName : secretsCollection.getNamedLists().keySet())
                    {
                        namedLists.put(listName, new NamedList(secretsCollection.getNamedLists().get(listName)));
                    }

                    for (String listName : namedLists.keySet())
                    {
                        removeDirectMembership(userId, listName, namedLists);
                    }

                    secretsCollection.setNamedLists(namedLists);
                }

                saveSecrets();
                userAccountMap.remove(userId);
            }
        }
    }


    /**
     * Retrieve any user definitions stored in the secrets collection.
     *
     * @return map of userIds to user details
     * @throws ConnectorCheckedException problem with the store
     */
    @Override
    public Map<String, UserAccount> getUsers() throws ConnectorCheckedException
    {
        super.checkSecretsStillValid();

        if (secretsStore != null)
        {
            SecretsCollection secretsCollection = secretsStore.getSecretsCollections().get(secretsCollectionName);

            if (secretsCollection != null)
            {
                return secretsCollection.getUsers();
            }
        }

        return null;
    }



    /**
     * Request a new token from the token API.
     *
     * @param tokenAPI request specification
     * @return new token or null
     */
    private String getToken(TokenAPI tokenAPI)
    {
        final String methodName = "getToken";

        if (tokenAPI != null)
        {
            /*
             * Determine the content type to use
             */
            String contentType = "application/json";

            if (tokenAPI.getContentType() != null)
            {
                contentType = tokenAPI.getContentType();
            }

            /*
             * Build the HTTP request
             */
            if (tokenAPI.getRequestBody() != null)
            {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(tokenAPI.getURL()))
                        .header("Content-Type", contentType)
                        .method(tokenAPI.getHttpRequestType(), buildRequestBody(contentType,
                                                                                tokenAPI.getRequestBody()))
                        .build();

                /*
                 * Close the client after the call so its selector thread and connection pool are released.
                 */
                try (HttpClient httpClient = HttpClient.newHttpClient())
                {
                    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                    if (response.statusCode() == 200)
                    {
                        return getTokenFromResponseBody(response.body(),
                                                        tokenAPI.getResponseBodyMapping());
                    }
                }
                catch (Exception error)
                {
                    super.logExceptionRecord(methodName,
                                             YAMLAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(error.getClass().getName(),
                                                                                                     methodName,
                                                                                                     error.getMessage()),
                                             error);
                    return null;
                }
            }
        }

        return null;
    }


    private HttpRequest.BodyPublisher buildRequestBody(String              contentType,
                                                       Map<String, Object> requestBodyParameters)
    {
        if ("application/json".equals(contentType))
        {
            return ofJSON(requestBodyParameters);
        }
        else if ("application/x-www-form-urlencoded".equals(contentType))
        {
            return ofForm(requestBodyParameters);
        }

        return null;
    }


    /**
     * Return the HTTPBodyPublisher populated with the data for the http request.
     *
     * @param data HTTP request parameters
     * @return populated HTTPBodyPublisher
     */
    public HttpRequest.BodyPublisher ofForm(Map<String, Object> data)
    {
        if (data != null)
        {
            StringBuilder body = new StringBuilder();

            for (String dataKey : data.keySet())
            {

                if (! body.isEmpty())
                {
                    body.append("&");
                }

                body.append(encode(dataKey))
                        .append("=")
                        .append(encode(data.get(dataKey)));
            }

            return HttpRequest.BodyPublishers.ofString(body.toString());
        }

        return null;
    }


    /**
     * Return the HTTPBodyPublisher populated with the data for the http request.
     *
     * @param data HTTP request parameters
     * @return populated HTTPBodyPublisher
     */
    public HttpRequest.BodyPublisher ofJSON(Map<String, Object> data)
    {
        if (data != null)
        {
            StringBuilder body = new StringBuilder();

            for (String dataKey : data.keySet())
            {
                if (! body.isEmpty())
                {
                    body.append(",");
                }
                else
                {
                    body.append("{");
                }

                body.append("\"")
                        .append(encode(dataKey))
                        .append("\":\"")
                        .append(encode(data.get(dataKey)))
                        .append("\"");
            }

            if (! body.isEmpty())
            {
                body.append("}");
                return HttpRequest.BodyPublishers.ofString(body.toString());
            }
        }

        return null;
    }


    /**
     * User to ensure the values supplied for the token API are using the required character set for HTTP.
     * This is probably unnecessary because it has already come through the object builder.
     *
     * @param obj object to convert
     * @return converted object
     */
    private String encode(Object obj)
    {
        return URLEncoder.encode(obj.toString(), StandardCharsets.UTF_8);
    }


    /**
     * Extract the token from the response body.
     *
     * @param responseBody response body from token service
     * @param responseBodyMapping information on how to map the results
     * @return token or null
     */
    @SuppressWarnings(value = "unchecked")
    private String getTokenFromResponseBody(String              responseBody,
                                            Map<String, String> responseBodyMapping)
    {
        final String methodName = "getTokenFromResponseBody";

        if ((responseBodyMapping == null) || (responseBodyMapping.isEmpty()))
        {
            /*
             * The whole response body is the token
             */
            return responseBody;
        }

        String tokenVariableName = responseBodyMapping.get(SecretsStoreCollectionProperty.TOKEN.getName());

        if (tokenVariableName != null)
        {
            try
            {
                /*
                 * Assuming the response body is JSON
                 */
                HashMap<String, Object> responseBodyValues = jsonObjectMapper.readValue(responseBody, HashMap.class);

                /*
                 * Any problem retrieving a map (ie it is null) should result in an exception which will be logged.
                 */
                Object token = responseBodyValues.get(tokenVariableName);

                if (token != null)
                {
                    return token.toString();
                }
            }
            catch (Exception error)
            {
                super.logExceptionRecord(methodName,
                                         YAMLAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(error.getClass().getName(),
                                                                                                 methodName,
                                                                                                 error.getMessage()),
                                         error);
            }
        }

        return null;
    }


    /**
     * Request that the subclass refreshes its secrets.
     *
     * @throws ConnectorCheckedException problem with secrets file
     */
    @Override
    protected void refreshSecrets() throws ConnectorCheckedException
    {
        final String methodName = "refreshSecrets";

        if (secretsStoreFile == null)
        {
            if (connectionBean.getEndpoint().getNetworkAddress() != null)
            {
                secretsStoreFile = new File(connectionBean.getEndpoint().getNetworkAddress());
            }
            else
            {
                throwMissingEndpointAddress(connectionBean.getDisplayName(), methodName);
            }
        }

        try
        {
            secretsStore = yamlObjectMapper.readValue(secretsStoreFile, SecretsStore.class);

            /*
             * The caches are built from the previous copy of the file.  They are replaced (rather than cleared)
             * so that a concurrent reader sees either the old or the new cache, and changes to existing users
             * and controls (passwords, status, named-list membership) take effect at the next refresh.
             */
            userAccountMap           = new HashMap<>();
            securityAccessControlMap = new HashMap<>();
        }
        catch (Exception error)
        {
            secretsStore = null;
            super.logRecord(methodName,
                            YAMLAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(error.getClass().getName(),
                                                                                    methodName,
                                                                                    error.getMessage()));
        }
    }


    /**
     * Request that the subclass save its secrets.
     *
     * @throws ConnectorCheckedException problem with secrets file
     */
    @Override
    protected void saveSecrets() throws ConnectorCheckedException
    {
        final String methodName = "saveSecrets";

        if (secretsStoreFile == null)
        {
            if (connectionBean.getEndpoint().getNetworkAddress() != null)
            {
                secretsStoreFile = new File(connectionBean.getEndpoint().getNetworkAddress());
            }
            else
            {
                throwMissingEndpointAddress(connectionBean.getDisplayName(), methodName);
            }
        }

        try
        {
            yamlObjectMapper.writeValue(secretsStoreFile, secretsStore);
        }
        catch (Exception error)
        {
            super.logRecord(methodName,
                            YAMLAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(error.getClass().getName(),
                                                                                    methodName,
                                                                                    error.getMessage()));

            /*
             * The caller must know that the change was not saved.
             */
            throw new ConnectorCheckedException(YAMLErrorCode.SECRETS_FILE_NOT_SAVED.getMessageDefinition(String.valueOf(secretsStoreFile),
                                                                                                         error.getClass().getName(),
                                                                                                         error.getMessage()),
                                                this.getClass().getName(),
                                                methodName,
                                                error);
        }
    }
}
