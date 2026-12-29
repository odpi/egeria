/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;


import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.OCFErrorCode;
import org.odpi.openmetadata.frameworks.connectors.properties.users.*;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.*;
import org.odpi.openmetadata.metadatasecurity.accessconnector.controls.OpenMetadataSecurityConfigurationProperty;
import org.odpi.openmetadata.metadatasecurity.accessconnector.ffdc.MetadataSecurityAuditCode;
import org.odpi.openmetadata.metadatasecurity.connectors.OpenMetadataSecurityConnector;
import org.odpi.openmetadata.metadatasecurity.ffdc.OpenMetadataSecurityAuditCode;
import org.odpi.openmetadata.metadatasecurity.ffdc.OpenMetadataSecurityErrorCode;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataSecurityAccessControl;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataUserAccount;
import org.odpi.openmetadata.metadatasecurity.OpenMetadataRepositorySecurity;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.AttributeTypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefPatch;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefSummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;

import java.util.*;


/**
 * OpenMetadataAccessSecurityConnector provides a specific security connector for Egeria's runtime
 * users that overrides the default behavior of the default open metadata security connectors that does
 * not allow any access to anything.  It provides a demonstration of how to implement a security connector that uses
 * an external secrets store.
 */
public class OpenMetadataAccessSecurityConnector extends OpenMetadataSecurityConnector implements OpenMetadataPlatformSecurity,
                                                                                                  OpenMetadataRepositorySecurity,
                                                                                                  OpenMetadataServerSecurity,
                                                                                                  OpenMetadataServiceSecurity,
                                                                                                  OpenMetadataElementSecurity,
                                                                                                  OpenMetadataUserSecurity
{
    /*
     * The properties of a user account (in its otherProperties) that list the governance zones for the elements
     * the user creates and withdraws, and for the elements the user publishes.
     */
    static final String DEFAULT_ZONES_PROPERTY_NAME = "defaultZones";
    static final String PUBLISH_ZONES_PROPERTY_NAME = "publishZones";

    /*
     * Standard group names
     */
    private String allUsersGroup            = OpenMetadataSecurityConfigurationProperty.ALL_USERS_GROUP.getDefaultValue();
    private String employeeUsersGroup       = OpenMetadataSecurityConfigurationProperty.EMPLOYEES_GROUP.getDefaultValue();
    private String externalUsersGroup       = OpenMetadataSecurityConfigurationProperty.EXTERNAL_USERS_GROUP.getDefaultValue();
    private String contractorUsersGroup     = OpenMetadataSecurityConfigurationProperty.CONTRACTORS_GROUP.getDefaultValue();
    private String digitalUsersGroup        = OpenMetadataSecurityConfigurationProperty.DIGITAL_USERS_GROUP.getDefaultValue();
    private String instanceOwnersGroup      = OpenMetadataSecurityConfigurationProperty.INSTANCE_OWNER_GROUP.getDefaultValue();
    private String existingMaintainersGroup = OpenMetadataSecurityConfigurationProperty.EXISTING_MAINTAINER_GROUP.getDefaultValue();
    private String newMaintainersGroup      = OpenMetadataSecurityConfigurationProperty.NEW_MAINTAINER_GROUP.getDefaultValue();

    private String serverAdministratorControl = OpenMetadataSecurityConfigurationProperty.SERVER_ADMINISTRATOR_CONTROL.getDefaultValue();
    private String serverOperatorsControl     = OpenMetadataSecurityConfigurationProperty.SERVER_OPERATORS_CONTROL.getDefaultValue();
    private String serverInvestigatorsControl = OpenMetadataSecurityConfigurationProperty.SERVER_INVESTIGATORS_CONTROL.getDefaultValue();

    private boolean pushDownZoneFilter = Boolean.parseBoolean(OpenMetadataSecurityConfigurationProperty.PUSH_DOWN_ZONE_FILTER.getDefaultValue());




    /**
     * Constructor sets up the security policies
     */
    public OpenMetadataAccessSecurityConnector()
    {
    }


    /**
     * Indicates that the connector is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        serverAdministratorControl = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.SERVER_ADMINISTRATOR_CONTROL.getName(),
                                                                          connectionBean.getConfigurationProperties(),
                                                                          OpenMetadataSecurityConfigurationProperty.SERVER_ADMINISTRATOR_CONTROL.getDefaultValue());

        serverOperatorsControl = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.SERVER_OPERATORS_CONTROL.getName(),
                                                                      connectionBean.getConfigurationProperties(),
                                                                      OpenMetadataSecurityConfigurationProperty.SERVER_OPERATORS_CONTROL.getDefaultValue());

        serverInvestigatorsControl = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.SERVER_INVESTIGATORS_CONTROL.getName(),
                                                                          connectionBean.getConfigurationProperties(),
                                                                          OpenMetadataSecurityConfigurationProperty.SERVER_INVESTIGATORS_CONTROL.getDefaultValue());


        instanceOwnersGroup   = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.INSTANCE_OWNER_GROUP.getName(),
                                                                          connectionBean.getConfigurationProperties(),
                                                                          OpenMetadataSecurityConfigurationProperty.INSTANCE_OWNER_GROUP.getDefaultValue());
        existingMaintainersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.EXISTING_MAINTAINER_GROUP.getName(),
                                                                          connectionBean.getConfigurationProperties(),
                                                                          OpenMetadataSecurityConfigurationProperty.EXISTING_MAINTAINER_GROUP.getDefaultValue());
        newMaintainersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.NEW_MAINTAINER_GROUP.getName(),
                                                                   connectionBean.getConfigurationProperties(),
                                                                   OpenMetadataSecurityConfigurationProperty.NEW_MAINTAINER_GROUP.getDefaultValue());
        allUsersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.ALL_USERS_GROUP.getName(),
                                                                       connectionBean.getConfigurationProperties(),
                                                                       OpenMetadataSecurityConfigurationProperty.ALL_USERS_GROUP.getDefaultValue());
        employeeUsersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.EMPLOYEES_GROUP.getName(),
                                                                           connectionBean.getConfigurationProperties(),
                                                                           OpenMetadataSecurityConfigurationProperty.EMPLOYEES_GROUP.getDefaultValue());
        contractorUsersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.CONTRACTORS_GROUP.getName(),
                                                                        connectionBean.getConfigurationProperties(),
                                                                        OpenMetadataSecurityConfigurationProperty.CONTRACTORS_GROUP.getDefaultValue());
        digitalUsersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.DIGITAL_USERS_GROUP.getName(),
                                                                         connectionBean.getConfigurationProperties(),
                                                                         OpenMetadataSecurityConfigurationProperty.DIGITAL_USERS_GROUP.getDefaultValue());
        externalUsersGroup = super.getStringConfigurationProperty(OpenMetadataSecurityConfigurationProperty.EXTERNAL_USERS_GROUP.getName(),
                                                                           connectionBean.getConfigurationProperties(),
                                                                           OpenMetadataSecurityConfigurationProperty.EXTERNAL_USERS_GROUP.getDefaultValue());
        pushDownZoneFilter = this.getPushDownZoneFilter(connectionBean.getConfigurationProperties());
    }


    /**
     * Return whether searches are to be filtered by the governance zones the user may read.  The filter is on
     * unless the configuration properties turn it off.
     *
     * @param configurationProperties the connection's configuration properties
     * @return flag
     */
    boolean getPushDownZoneFilter(Map<String, Object> configurationProperties)
    {
        if ((configurationProperties != null) &&
                (configurationProperties.containsKey(OpenMetadataSecurityConfigurationProperty.PUSH_DOWN_ZONE_FILTER.getName())))
        {
            return super.getBooleanConfigurationProperty(OpenMetadataSecurityConfigurationProperty.PUSH_DOWN_ZONE_FILTER.getName(),
                                                         configurationProperties);
        }

        return Boolean.parseBoolean(OpenMetadataSecurityConfigurationProperty.PUSH_DOWN_ZONE_FILTER.getDefaultValue());
    }


    /**
     * Return the list of defined users.
     *
     * @param userAccountStatus status of the user - or null for any status
     * @param userAccountType   type of user - or null for any type
     * @return list of userIds
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public List<String> getUserList(UserAccountStatus userAccountStatus,
                                    UserAccountType   userAccountType) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException
    {
        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        Map<String, UserAccount> users = secretsStoreConnector.getUsers();
                        if (users != null)
                        {
                            List<String> userIds = new ArrayList<>();

                            for (String userId : users.keySet())
                            {
                                if (userId != null)
                                {
                                    UserAccount userAccount = users.get(userId);

                                    if (userAccount != null)
                                    {
                                        if ((userAccountStatus == null) || (userAccountStatus == userAccount.getUserAccountStatus()))
                                        {
                                            if ((userAccountType == null) || (userAccountType == userAccount.getUserAccountType()))
                                            {
                                                userIds.add(userId);
                                            }
                                        }
                                    }
                                }
                            }
                            return userIds;
                        }
                    }
                    catch (ConnectorCheckedException error)
                    {
                        // No users
                    }
                }
            }
        }

        return null;
    }


    /**
     * Retrieve information about a specific user.  This is used during a user's request for a token
     *
     * @param userId calling user
     * @return security properties about the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public OpenMetadataUserAccount getUserAccount(String userId) throws UserNotAuthorizedException,
                                                                        InvalidParameterException,
                                                                        PropertyServerException
    {
        final String methodName = "getUserAccount";

        /*
         * A secrets store returns null when it has no account for the user, and throws an exception when it
         * cannot be read.  These must not be confused: if a store that could not be read holds the account,
         * reporting the user as unknown would hide the failure (and, for example, an administrator would be
         * treated as an ordinary user).  So every store is tried, and the first read failure is remembered.
         */
        Exception readFailure = null;

        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        UserAccount userAccount = secretsStoreConnector.getUser(userId);

                        if (userAccount != null)
                        {
                            if (userAccount.getUserAccountStatus() == UserAccountStatus.CREDENTIALS_EXPIRED)
                            {
                                logRecord(methodName, OpenMetadataSecurityAuditCode.EXPIRED_USER.getMessageDefinition(userId));
                            }

                            return new OpenMetadataUserAccount(userId, userAccount);
                        }
                    }
                    catch (Exception error)
                    {
                        if (readFailure == null)
                        {
                            readFailure = error;
                        }
                    }
                }
            }
        }

        if (readFailure != null)
        {
            /*
             * No store returned the account, but at least one could not be read, so it is not known
             * whether the user exists.
             */
            throwUserDirectoryUnavailable(userId, "retrieve", readFailure, methodName);
        }

        throwUnknownUser(userId, null, methodName);
        return null; // not reached
    }


    /**
     * Check that the user is valid.
     *
     * @param userId calling user
     * @param methodName calling method
     * @return user account of exception
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    private OpenMetadataUserAccount getActiveUserAccount(String userId,
                                                         String methodName) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException
    {
        OpenMetadataUserAccount userAccount = this.getUserAccount(userId);

        if ((userAccount != null) && (userAccount.getUserAccountStatus() == UserAccountStatus.AVAILABLE))
        {
            return userAccount;
        }

        throwUnknownUser(userId, null, methodName);
        return null; // not reached
    }


    /**
     * Update/create information about a specific user.  This is used to update user details nd reset the password.
     *
     * @param userAccount security properties about the user
     * @throws UserNotAuthorizedException user not recognized
     * @throws InvalidParameterException a secrets store rejected the account - for example because it asks
     *                                   to remove a role that the user inherits through a nested list
     * @throws PropertyServerException a secrets store could not be updated, so the account may not have been saved
     */
    @Override
    public void setUserAccount(OpenMetadataUserAccount userAccount) throws UserNotAuthorizedException,
                                                                            InvalidParameterException,
                                                                            PropertyServerException
    {
        final String methodName = "updateUserAccount";

        boolean   accountSaved = false;
        Exception saveFailure  = null;

        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        secretsStoreConnector.saveUser(userAccount.getUserId(), userAccount);
                        accountSaved = true;
                    }
                    catch (ConnectorCheckedException error)
                    {
                        if (error.getReportedHTTPCode() == 400)
                        {
                            /*
                             * The store rejected the request itself (it is unchanged), so this is the caller's
                             * problem rather than an unavailable user directory.  Other codes - including the
                             * store's own authorization failures - mean the user directory could not be used.
                             */
                            throw new InvalidParameterException(error, "userAccount");
                        }

                        if (saveFailure == null)
                        {
                            saveFailure = error;
                        }
                    }
                    catch (Exception error)
                    {
                        /*
                         * A store that cannot be updated is an error, not an unknown user.  The other stores
                         * are still updated, and the first failure is reported once they have all been tried.
                         */
                        if (saveFailure == null)
                        {
                            saveFailure = error;
                        }
                    }
                }
            }
        }

        if (saveFailure != null)
        {
            throwUserDirectoryUnavailable(userAccount.getUserId(), "save", saveFailure, methodName);
        }

        if (! accountSaved)
        {
            throwUnknownUser(userAccount.getUserId(), null, methodName);
        }

        logRecord(methodName, OpenMetadataSecurityAuditCode.ADDING_USER.getMessageDefinition(userAccount.getUserId()));
    }


    /**
     * Delete information about a specific user.
     *
     * @param userId      calling user
     * @throws UserNotAuthorizedException user not recognized
     * @throws PropertyServerException a secrets store could not be read or updated, so the account may still exist
     */
    @Override
    public void deleteUserAccount(String userId) throws UserNotAuthorizedException,
                                                        PropertyServerException
    {
        final String methodName = "deleteUserAccount";

        boolean   accountDeleted = false;
        Exception deleteFailure  = null;

        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        if (secretsStoreConnector.getUser(userId) != null)
                        {
                            secretsStoreConnector.deleteUser(userId);
                            accountDeleted = true;
                        }
                    }
                    catch (Exception error)
                    {
                        /*
                         * A store that cannot be read or updated may still hold the account, so this is an
                         * error, not an unknown user.  The other stores are still processed, and the first
                         * failure is reported once they have all been tried.
                         */
                        if (deleteFailure == null)
                        {
                            deleteFailure = error;
                        }
                    }
                }
            }
        }

        if (deleteFailure != null)
        {
            throwUserDirectoryUnavailable(userId, "delete", deleteFailure, methodName);
        }

        if (! accountDeleted)
        {
            throwUnknownUser(userId, null, methodName);
        }

        logRecord(methodName, OpenMetadataSecurityAuditCode.REMOVING_USER.getMessageDefinition(userId));
    }


    /**
     * Add a user as a direct member of a security list (a security role or group), leaving the rest of their
     * account unchanged.  The user must have an account.  The user is added in every secrets store that
     * defines the list.
     *
     * @param userId user to add
     * @param securityListName name of a security list that is already defined
     * @throws InvalidParameterException  the security list is not defined, or no secrets store supports the request.
     * @throws UserNotAuthorizedException the user is not known.
     * @throws PropertyServerException the user directory could not be used.
     */
    @Override
    public void addUserToSecurityList(String userId,
                                      String securityListName) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {
        final String methodName = "addUserToSecurityList";

        /*
         * Throws an exception if the user is unknown, or the user directory cannot be read.
         */
        this.getUserAccount(userId);

        this.changeSecurityListMembership(userId, securityListName, true, methodName);

        logRecord(methodName, OpenMetadataSecurityAuditCode.ADDING_USER_TO_SECURITY_LIST.getMessageDefinition(userId, securityListName));
    }


    /**
     * Remove a user's membership of a security list (a security role or group), leaving the rest of their
     * account unchanged.  The user is removed in every secrets store that defines the list.  The user does not
     * need to have an account, so that the lists can be tidied up after an account has gone.
     *
     * @param userId user to remove
     * @param securityListName name of a security list
     * @throws InvalidParameterException  the security list is not defined, the membership is inherited through a
     *                                    nested list, or no secrets store supports the request.
     * @throws UserNotAuthorizedException not thrown by this connector.
     * @throws PropertyServerException the user directory could not be used.
     */
    @Override
    public void removeUserFromSecurityList(String userId,
                                           String securityListName) throws UserNotAuthorizedException,
                                                                           InvalidParameterException,
                                                                           PropertyServerException
    {
        final String methodName = "removeUserFromSecurityList";

        this.changeSecurityListMembership(userId, securityListName, false, methodName);

        logRecord(methodName, OpenMetadataSecurityAuditCode.REMOVING_USER_FROM_SECURITY_LIST.getMessageDefinition(userId, securityListName));
    }


    /**
     * Add or remove a user's membership of a security list in every secrets store.  A store that does not
     * define the list is skipped, as long as at least one store does.
     *
     * @param userId user
     * @param securityListName name of the security list
     * @param add true to add, false to remove
     * @param methodName calling method
     * @throws InvalidParameterException  the request was rejected by a store, or no store defines the list
     * @throws PropertyServerException a store could not be used
     */
    private void changeSecurityListMembership(String  userId,
                                              String  securityListName,
                                              boolean add,
                                              String  methodName) throws InvalidParameterException,
                                                                         PropertyServerException
    {
        final String unknownListMessageId = OCFErrorCode.UNKNOWN_NAMED_LIST.getMessageDefinition().getMessageId();

        boolean                   changed       = false;
        ConnectorCheckedException unknownList   = null;
        Exception                 storeFailure  = null;

        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        if (add)
                        {
                            secretsStoreConnector.addUserToNamedList(userId, securityListName);
                        }
                        else
                        {
                            secretsStoreConnector.removeUserFromNamedList(userId, securityListName);
                        }

                        changed = true;
                    }
                    catch (ConnectorCheckedException error)
                    {
                        if (unknownListMessageId.equals(error.getReportedErrorMessageId()))
                        {
                            /*
                             * This store does not define the list - another may.
                             */
                            if (unknownList == null)
                            {
                                unknownList = error;
                            }
                        }
                        else if (error.getReportedHTTPCode() == 400)
                        {
                            /*
                             * The store rejected the request (for example an inherited membership, or a store
                             * that cannot change its lists).
                             */
                            throw new InvalidParameterException(error, "securityListName");
                        }
                        else if (storeFailure == null)
                        {
                            storeFailure = error;
                        }
                    }
                    catch (Exception error)
                    {
                        if (storeFailure == null)
                        {
                            storeFailure = error;
                        }
                    }
                }
            }
        }

        if (storeFailure != null)
        {
            throwUserDirectoryUnavailable(userId, add ? "add to security list " + securityListName : "remove from security list " + securityListName, storeFailure, methodName);
        }

        if ((! changed) && (unknownList != null))
        {
            throw new InvalidParameterException(unknownList, "securityListName");
        }

        if (! changed)
        {
            throw new InvalidParameterException(OpenMetadataSecurityErrorCode.SECURITY_LIST_UPDATE_NOT_SUPPORTED.getMessageDefinition(this.getClass().getName(),
                                                                                                                                     methodName,
                                                                                                                                     userId,
                                                                                                                                     securityListName),
                                                this.getClass().getName(),
                                                methodName,
                                                "securityListName");
        }
    }


    /**
     * Retrieve information about a specific security access control.
     *
     * @param controlName calling user
     * @return security access control
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public OpenMetadataSecurityAccessControl getSecurityAccessControl(String controlName) throws UserNotAuthorizedException,
                                                                                                 InvalidParameterException,
                                                                                                 PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(controlName);

        if (securityAccessControl != null)
        {
            return new OpenMetadataSecurityAccessControl(controlName, securityAccessControl);
        }

        return null;
    }


    /**
     * Create/update information about a specific security access control.
     *
     * @param securityAccessControl control properties
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void setSecurityAccessControl(OpenMetadataSecurityAccessControl securityAccessControl) throws UserNotAuthorizedException,
                                                                                                         InvalidParameterException,
                                                                                                         PropertyServerException
    {
        final String methodName = "setSecurityAccessControl";

        boolean accountSaved = false;

        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        secretsStoreConnector.saveSecurityAccessControl(securityAccessControl.getControlName(), securityAccessControl);
                        accountSaved = true;
                    }
                    catch (ConnectorCheckedException error)
                    {
                        throwUnknownControl(securityAccessControl.getControlName(), error, methodName);
                    }
                }
            }
        }

        if (! accountSaved)
        {
            throwUnknownControl(securityAccessControl.getControlName(), null, methodName);
        }

        logRecord(methodName, OpenMetadataSecurityAuditCode.ADDING_CONTROL.getMessageDefinition(securityAccessControl.getControlName()));

    }


    /**
     * Delete information about a specific security access control.
     *
     * @param controlName calling user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void deleteSecurityAccessControl(String controlName) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException
    {
        final String methodName = "deleteSecurityAccessControl";

        boolean controlDeleted = false;

        if (secretsStoreConnectorMap != null)
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        if (secretsStoreConnector.getSecurityAccessControl(controlName) != null)
                        {
                            secretsStoreConnector.deleteSecurityAccessControl(controlName);
                            controlDeleted = true;
                        }
                    }
                    catch (ConnectorCheckedException error)
                    {
                        throwUnknownControl(controlName, error, methodName);
                    }
                }
            }
        }

        if (! controlDeleted)
        {
            throwUnknownControl(controlName, null, methodName);
        }

        logRecord(methodName, OpenMetadataSecurityAuditCode.REMOVING_CONTROL.getMessageDefinition(controlName));
    }


    /**
     * This method does the lookup of the user and group in the secrets store.
     *
     * @param userId                calling user
     * @param securityAccessControl control
     * @param accessOperation       operation
     * @param isUserOwner           is the user the owner of the element?
     * @param maintainers           list of maintainers
     *
     * @return boolean indicating that they are not members of the group
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    protected boolean validateUserInGroup(String                userId,
                                          SecurityAccessControl securityAccessControl,
                                          boolean               isUserOwner,
                                          List<String>          maintainers,
                                          String                accessOperation) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName = "validateUserInGroup";

        /*
         * The user must have a valid account.
         */
        OpenMetadataUserAccount userAccount = this.getActiveUserAccount(userId, methodName);

        assert  (userAccount != null);

        /*
         * If there is no security control, then all users can access this element.
         */
        if ((securityAccessControl == null) || (securityAccessControl.getAssociatedSecurityList() == null))
        {
            return true;
        }

        List<String> associatedSecurityList = securityAccessControl.getAssociatedSecurityList().get(accessOperation);

        if (associatedSecurityList == null)
        {
            associatedSecurityList = securityAccessControl.getAssociatedSecurityList().get(AccessOperation.DEFAULT.name());
        }

        /*
         * If there is no security list, then all users can access this element.
         */
        if (associatedSecurityList == null)
        {
            return true;
        }


        /*
         * Does the security list permit any user to access this service?
         */
        if (associatedSecurityList.contains(allUsersGroup))
        {
            return true;
        }



        /*
         * Does the account type match one of the listed groups?
         */
        if (((userAccount.getUserAccountType() == UserAccountType.EMPLOYEE) && (associatedSecurityList.contains(employeeUsersGroup))) ||
            ((userAccount.getUserAccountType() == UserAccountType.CONTRACTOR) && (associatedSecurityList.contains(contractorUsersGroup))) ||
            ((userAccount.getUserAccountType() == UserAccountType.EXTERNAL) && (associatedSecurityList.contains(externalUsersGroup))) ||
            ((userAccount.getUserAccountType() == UserAccountType.DIGITAL) && (associatedSecurityList.contains(digitalUsersGroup))))
        {
            return true;
        }

        if (maintainers != null)
        {
            if (maintainers.contains(userId))
            {
                if (associatedSecurityList.contains(existingMaintainersGroup))
                {
                    return true;
                }
            }
            else
            {
                if (associatedSecurityList.contains(newMaintainersGroup))
                {
                    return true;
                }
            }
        }

        if ((isUserOwner) && (associatedSecurityList.contains(instanceOwnersGroup)))
        {
            return true;
        }

        if (userAccount.getSecurityGroups() != null)
        {
            for (String securityGroupName : userAccount.getSecurityGroups())
            {
                if (associatedSecurityList.contains(securityGroupName))
                {
                    return true;
                }
            }
        }

        if (userAccount.getSecurityRoles() != null)
        {
            for (String securityRoleName : userAccount.getSecurityRoles())
            {
                if (associatedSecurityList.contains(securityRoleName))
                {
                    return true;
                }
            }
        }

        /*
         * Finally, a user has full access to a governance zone that has the same name as the user's userId.
         */
        return ((securityAccessControl.getControlTypeName().equals(OpenMetadataType.GOVERNANCE_ZONE.typeName)
                && (userId.equals(securityAccessControl.getControlDisplayName()))));
    }


    /**
     * Check that the calling user is authorized to create new servers.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForNewServer(String userId) throws UserNotAuthorizedException,
                                                                InvalidParameterException,
                                                                PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverAdministratorControl);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserForNewServer(userId);
    }


    /**
     * Check that the calling user is authorized to issue operator requests to the OMAG Server Platform.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserAsOperatorForPlatform(String   userId) throws UserNotAuthorizedException,
                                                                           InvalidParameterException,
                                                                           PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverOperatorsControl);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserAsOperatorForPlatform(userId);
    }


    /**
     * Check that the calling user is authorized to issue diagnostic requests to the OMAG Server Platform.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserAsInvestigatorForPlatform(String userId) throws UserNotAuthorizedException,
                                                                             InvalidParameterException,
                                                                             PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverInvestigatorsControl);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserAsInvestigatorForPlatform(userId);
    }


    /**
     * Check that the calling user is authorized to issue a (any) request to the OMAG Server Platform.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForServer(String   userId) throws UserNotAuthorizedException,
                                                               InvalidParameterException,
                                                               PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverName);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserForServer(userId);
    }


    /**
     * Check that the calling user is authorized to update the configuration for a server.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserAsServerAdmin(String   userId) throws UserNotAuthorizedException,
                                                                   InvalidParameterException,
                                                                   PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverAdministratorControl);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserAsServerAdmin(userId);
    }


    /**
     * Check that the calling user is authorized to issue operator requests to the OMAG Server.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserAsServerOperator(String   userId) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverOperatorsControl);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserAsServerOperator(userId);
    }


    /**
     * Check that the calling user is authorized to issue operator requests to the OMAG Server.
     *
     * @param userId calling user
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserAsServerInvestigator(String   userId) throws UserNotAuthorizedException,
                                                                          InvalidParameterException,
                                                                          PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serverInvestigatorsControl);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserAsServerInvestigator(userId);
    }


    /**
     * Check that the calling user is authorized to issue this request.
     *
     * @param userId calling user
     * @param serviceName name of called service
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForService(String userId,
                                        String serviceName) throws UserNotAuthorizedException,
                                                                   InvalidParameterException,
                                                                   PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serviceName);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserForService(userId, serviceName);
    }


    /**
     * Check that the calling user is authorized to issue this specific request.
     *
     * @param userId calling user
     * @param serviceName name of called service
     * @param serviceOperationName name of called operation
     *
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForServiceOperation(String   userId,
                                                 String   serviceName,
                                                 String   serviceOperationName) throws UserNotAuthorizedException,
                                                                                       InvalidParameterException,
                                                                                       PropertyServerException
    {
        SecurityAccessControl securityAccessControl = this.getSecurityAccessControlFromStore(serviceName);

        if (this.validateUserInGroup(userId,
                                     securityAccessControl,
                                     false,
                                     null,
                                     AccessOperation.DEFAULT.name()))
        {
            return;
        }

        super.validateUserForServiceOperation(userId, serviceName, serviceOperationName);
    }


    /**
     * Returns the named security access control
     *
     * @param controlName name of the zone
     * @return security control or null if not found
     */
    SecurityAccessControl getSecurityAccessControlFromStore(String controlName)
    {
        final String methodName = "getSecurityAccessControlFromStore";

        if ((controlName != null) && (secretsStoreConnectorMap != null))
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        SecurityAccessControl accessControl = secretsStoreConnector.getSecurityAccessControl(controlName);

                        if (accessControl != null)
                        {
                            return accessControl;
                        }
                    }
                    catch (Exception secretsStoreError)
                    {
                        super.logRecord(methodName,
                                        MetadataSecurityAuditCode.SECRETS_STORE_EXCEPTION.getMessageDefinition(serverName,
                                                                                                               secretsStoreError.getClass().getName(),
                                                                                                               controlName,
                                                                                                               AccessOperation.DEFAULT.getName(),
                                                                                                               secretsStoreError.getMessage()));

                    }
                }
            }
        }

        return null;
    }


    /**
     * Returns the list of security lists associated with the zone and operation.
     * If none are found, no-one may perform the operation on the zone's elements (through this zone).
     *
     * @param zoneName name of the zone
     * @param operation operation to check
     * @return list of security groups
     */
    protected List<String> getAssociatedSecurityListForZone(String          zoneName,
                                                            AccessOperation operation)
    {
        final String methodName = "getAssociatedSecurityListForZone";

        if ((zoneName != null) && (secretsStoreConnectorMap != null))
        {
            for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
            {
                if (secretsStoreConnector != null)
                {
                    try
                    {
                        SecurityAccessControl accessControl = secretsStoreConnector.getSecurityAccessControl(zoneName);

                        if (accessControl != null)
                        {
                            Map<String, List<String>> associatedSecurityList = accessControl.getAssociatedSecurityList();

                            if (associatedSecurityList != null)
                            {
                                if (associatedSecurityList.get(operation.name()) != null)
                                {
                                    return associatedSecurityList.get(operation.name());
                                }

                                /*
                                 * Linking to an element does not change it, so anyone who can read it can do so unless the zone says otherwise.
                                 */
                                if ((operation == AccessOperation.ATTACH_TO) && (associatedSecurityList.get(AccessOperation.READ.name()) != null))
                                {
                                    return associatedSecurityList.get(AccessOperation.READ.name());
                                }

                                if (associatedSecurityList.get(AccessOperation.DEFAULT.name()) != null)
                                {
                                    return associatedSecurityList.get(AccessOperation.DEFAULT.name());
                                }
                            }
                        }
                    }
                    catch (Exception secretsStoreError)
                    {
                        super.logRecord(methodName,
                                        MetadataSecurityAuditCode.SECRETS_STORE_EXCEPTION.getMessageDefinition(serverName,
                                                                                                               secretsStoreError.getClass().getName(),
                                                                                                               zoneName,
                                                                                                               operation.name(),
                                                                                                               secretsStoreError.getMessage()));

                    }
                }
            }
        }

        return null;
    }


    /**
     * Determine the appropriate setting for the governance zones.
     *
     * @param defaultZoneSetting default setting of the supported zones
     * @param accessOperation list to retrieve
     * @param userId name of the user
     *
     * @return list of supported zones for the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    private List<String> getZonesForUser(List<String>    defaultZoneSetting,
                                         String          accessOperation,
                                         String          userId) throws UserNotAuthorizedException,
                                                                        InvalidParameterException,
                                                                        PropertyServerException
    {
        final String methodName = "getZonesForUser";

        /*
         * The user must have a valid account.
         */
        OpenMetadataUserAccount userAccount = this.getActiveUserAccount(userId, methodName);

        HashSet<String> returnZones = new HashSet<>();

        if (defaultZoneSetting != null)
        {
            returnZones.addAll(defaultZoneSetting);
        }

        if ((userAccount != null) &&
                (userAccount.getOtherProperties() != null) &&
                (userAccount.getOtherProperties().containsKey(accessOperation) &&
                        (userAccount.getOtherProperties().get(accessOperation) instanceof List<?> zoneAccessList)))
        {
            for (Object zoneName : zoneAccessList)
            {
                if (zoneName instanceof String zoneNameString)
                {
                    returnZones.add(zoneNameString);
                }
            }
        }

        if (returnZones.isEmpty())
        {
            return null;
        }

        return new ArrayList<>(returnZones);
    }


    /**
     * Determine the appropriate setting for the default zones depending on the user and the
     * default zones set up for the service.  This is called whenever an element is created.
     *
     * @param initialZones default setting of the default zones
     * @param typeName type of the element
     * @param serviceName name of the called service
     * @param userId name of the user
     *
     * @return list of default zones for the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public List<String> getDefaultZonesForUser(List<String> initialZones,
                                               String       typeName,
                                               String       serviceName,
                                               String       userId) throws UserNotAuthorizedException,
                                                                           InvalidParameterException,
                                                                           PropertyServerException
    {
        return this.getZonesForUser(initialZones, DEFAULT_ZONES_PROPERTY_NAME, userId);
    }


    /**
     * Return the governance zones to set on an element that the user is publishing.  They are the zones listed
     * in the publishZones property of the user's account, and they replace the element's current zones.
     * An account with a publishZones property that is empty (or null) removes all of the element's zones,
     * making it visible to everyone.  An account with no publishZones property at all does not say what
     * publishing means for this user, and the request is refused.
     *
     * @param currentZones the zones that the element is in now - they are not relevant
     * @param typeName type of the element
     * @param serviceName name of the called service
     * @param userId name of the user
     *
     * @return list of published zones for the user - an empty list to remove all zones
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request, or their
     *                                    account does not define the publish zones.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public List<String> getPublishZonesForUser(List<String> currentZones,
                                               String       typeName,
                                               String       serviceName,
                                               String       userId) throws UserNotAuthorizedException,
                                                                           InvalidParameterException,
                                                                           PropertyServerException
    {
        return this.getDefinedZonesForUser(PUBLISH_ZONES_PROPERTY_NAME, "publish", typeName, userId);
    }


    /**
     * Return the governance zones to set on an element that the user is withdrawing.  They are the zones listed
     * in the defaultZones property of the user's account - the zones that the user's new elements are created
     * in - and they replace the element's current zones.  An account with a defaultZones property that is empty
     * (or null) removes all of the element's zones.  An account with no defaultZones property at all does not
     * say what withdrawing means for this user, and the request is refused.
     *
     * @param currentZones the zones that the element is in now - they are not relevant
     * @param typeName type of the element
     * @param serviceName name of the called service
     * @param userId name of the user
     *
     * @return list of zones for a withdrawn element - an empty list to remove all zones
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request, or their
     *                                    account does not define the default zones.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public List<String> getWithdrawZonesForUser(List<String> currentZones,
                                                String       typeName,
                                                String       serviceName,
                                                String       userId) throws UserNotAuthorizedException,
                                                                            InvalidParameterException,
                                                                            PropertyServerException
    {
        return this.getDefinedZonesForUser(DEFAULT_ZONES_PROPERTY_NAME, "withdraw", typeName, userId);
    }


    /**
     * Return the list of zones held in a named property of the user's account.  The property must be present:
     * its absence is not taken to mean "no zones", because removing an element's zones opens it to everyone.
     * A property that is present with no value, or with an empty list, does mean "no zones".
     *
     * @param propertyName name of the property in the account's otherProperties
     * @param requestName what the user is trying to do - for the error message
     * @param typeName type of the element
     * @param userId name of the user
     *
     * @return list of zones - an empty list if the property says there are none
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the user has no active account, or the account does not have the property.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    private List<String> getDefinedZonesForUser(String propertyName,
                                                String requestName,
                                                String typeName,
                                                String userId) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {
        final String methodName = "getDefinedZonesForUser";

        /*
         * The user must have a valid account.
         */
        OpenMetadataUserAccount userAccount = this.getActiveUserAccount(userId, methodName);

        if ((userAccount == null) ||
                (userAccount.getOtherProperties() == null) ||
                (! userAccount.getOtherProperties().containsKey(propertyName)))
        {
            throwUndefinedZonesForUser(userId, requestName, typeName, propertyName, methodName);

            return null; // not reached
        }

        /*
         * The order the zones are listed in is kept, and a zone listed twice is returned once.
         */
        Set<String> zones = new LinkedHashSet<>();

        if (userAccount.getOtherProperties().get(propertyName) instanceof List<?> zoneList)
        {
            for (Object zoneName : zoneList)
            {
                if ((zoneName instanceof String zoneNameString) && (! zoneNameString.isBlank()))
                {
                    zones.add(zoneNameString);
                }
            }
        }

        return new ArrayList<>(zones);
    }

    /*============================================================================
     * OpenMetadataElementSecurity assures the access to open metadata elements.
     * There is one set of methods for unanchored elements an one for anchors and their members.
     */


    /**
     * Determine whether the user is permitted to perform the desired operation based on the element's zones.
     * An element in no zones is open to every active user.  Otherwise, the user needs one of the element's zones
     * to permit the operation.  A zone named after the user is the user's own, and a zone with no security
     * access control permits no-one.
     *
     * @param userId identifier of user
     * @param classifications list of classifications from entity
     * @param operation operation that they wish to perform
     * @param maintainers list of maintainers of the entity
     * @param repositoryHelper manipulates repository service objects
     * @param serviceName calling service
     * @param methodName calling method
     * @return true if the user is permitted
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    protected boolean validateZoneAccess(String                  userId,
                                         List<Classification>    classifications,
                                         AccessOperation         operation,
                                         List<String>            maintainers,
                                         OMRSRepositoryHelper    repositoryHelper,
                                         String                  serviceName,
                                         String                  methodName) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException
    {
        /*
         * The user must have a valid account.
         */
        OpenMetadataUserAccount userAccount = this.getActiveUserAccount(userId, methodName);

        assert userAccount != null;

        /*
         * Other security checks are driven by the zone membership classification
         */
        if (classifications != null)
        {
            List<String> zoneMembership = this.getZoneMembership(classifications,
                                                                 repositoryHelper,
                                                                 serviceName,
                                                                 methodName);

            if ((zoneMembership != null) && (! zoneMembership.isEmpty()))
            {
                int securedZoneCount = 0;
                for (String zoneName : zoneMembership)
                {
                    if (userId.equals(zoneName))
                    {
                        return true;
                    }
                    else if (zoneName != null)
                    {
                        /*
                         * Every named zone is secured.  A zone with no security access control, or whose control
                         * has neither a list for this operation nor a DEFAULT list, grants access to no-one.  The
                         * element may still be accessible through one of its other zones.
                         */
                        securedZoneCount++;

                        List<String> associatedSecurityList = getAssociatedSecurityListForZone(zoneName, operation);

                        if (associatedSecurityList != null)
                        {
                            if (this.isAccountInSecurityList(userAccount, associatedSecurityList))
                            {
                                return true;
                            }

                            List<String> instanceBasedLists = this.getInstanceBasedGroups(userId, classifications, maintainers, repositoryHelper);

                            if (instanceBasedLists != null)
                            {
                                for (String groupName : instanceBasedLists)
                                {
                                    if (associatedSecurityList.contains(groupName))
                                    {
                                        return true;
                                    }
                                }
                            }
                        }
                    }
                }

                if (securedZoneCount > 0)
                {
                    return false;
                }
            }
        }

        /*
         * If this point is reached, the user has access.
         */
        return true;
    }


    /**
     * Does a zone's security list name the user's account through a group that does not depend on the element:
     * every user, the account's type, or one of its security groups or roles?
     *
     * @param userAccount user's account
     * @param associatedSecurityList security list for the zone and operation
     * @return boolean
     */
    private boolean isAccountInSecurityList(OpenMetadataUserAccount userAccount,
                                            List<String>            associatedSecurityList)
    {
        /*
         * Does the security list permit any user to access this service?
         */
        if (associatedSecurityList.contains(allUsersGroup))
        {
            return true;
        }

        /*
         * Does the account type match one of the listed groups?
         */
        if (((userAccount.getUserAccountType() == UserAccountType.EMPLOYEE) && (associatedSecurityList.contains(employeeUsersGroup))) ||
                ((userAccount.getUserAccountType() == UserAccountType.CONTRACTOR) && (associatedSecurityList.contains(contractorUsersGroup))) ||
                ((userAccount.getUserAccountType() == UserAccountType.EXTERNAL) && (associatedSecurityList.contains(externalUsersGroup))) ||
                ((userAccount.getUserAccountType() == UserAccountType.DIGITAL) && (associatedSecurityList.contains(digitalUsersGroup))))
        {
            return true;
        }

        if (userAccount.getSecurityGroups() != null)
        {
            for (String securityGroupName : userAccount.getSecurityGroups())
            {
                if (associatedSecurityList.contains(securityGroupName))
                {
                    return true;
                }
            }
        }

        if (userAccount.getSecurityRoles() != null)
        {
            for (String securityRoleName : userAccount.getSecurityRoles())
            {
                if (associatedSecurityList.contains(securityRoleName))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Return the governance zones whose elements this user could be permitted to read.  This mirrors
     * validateZoneAccess() for the READ operation.  A zone is included if its security list names the user's
     * account (see isAccountInSecurityList()), or names a group whose membership depends on the element - the
     * user's own private group, instance owners, or existing or new maintainers - since the user may be in it for
     * some elements.  The zone named after the user is always included.  Zones without a control grant no-one
     * access, so only the zones with a control need to be considered - which is why every secrets store must be
     * able to list its controls.
     * <br><br>
     * The list is returned unless the pushDownZoneFilter configuration property is set to false.  The filter relies
     * on the zones held in the Anchors classifications being up to date.
     *
     * @param userId calling user
     * @param serviceName calling service
     * @param methodName calling method
     * @return list of zone names, or null to leave the query unfiltered
     */
    @Override
    public List<String> getReadableZonesForUser(String userId,
                                                String serviceName,
                                                String methodName)
    {
        if ((! pushDownZoneFilter) || (userId == null) || (secretsStoreConnectorMap == null))
        {
            return null;
        }

        OpenMetadataUserAccount userAccount;

        try
        {
            userAccount = this.getActiveUserAccount(userId, methodName);
        }
        catch (Exception notActive)
        {
            /*
             * The request will be refused by the element checks.
             */
            return null;
        }

        if (userAccount == null)
        {
            return null;
        }

        Set<String> controlNames = new HashSet<>();

        for (SecretsStoreConnector secretsStoreConnector : secretsStoreConnectorMap.values())
        {
            if (secretsStoreConnector != null)
            {
                try
                {
                    Map<String, SecurityAccessControl> controls = secretsStoreConnector.getSecurityAccessControls();

                    if (controls == null)
                    {
                        /*
                         * This secrets store cannot list its controls, so the readable zones are not known.
                         */
                        return null;
                    }

                    controlNames.addAll(controls.keySet());
                }
                catch (Exception secretsStoreError)
                {
                    super.logRecord(methodName,
                                    MetadataSecurityAuditCode.SECRETS_STORE_EXCEPTION.getMessageDefinition(serverName,
                                                                                                           secretsStoreError.getClass().getName(),
                                                                                                           "*",
                                                                                                           AccessOperation.READ.name(),
                                                                                                           secretsStoreError.getMessage()));
                    return null;
                }
            }
        }

        List<String> instanceBasedGroups = List.of(userId, instanceOwnersGroup, existingMaintainersGroup, newMaintainersGroup);
        Set<String>  readableZones       = new HashSet<>();

        readableZones.add(userId);

        for (String zoneName : controlNames)
        {
            List<String> associatedSecurityList = this.getAssociatedSecurityListForZone(zoneName, AccessOperation.READ);

            if (associatedSecurityList != null)
            {
                if (this.isAccountInSecurityList(userAccount, associatedSecurityList))
                {
                    readableZones.add(zoneName);
                }
                else
                {
                    for (String groupName : instanceBasedGroups)
                    {
                        if (associatedSecurityList.contains(groupName))
                        {
                            readableZones.add(zoneName);
                            break;
                        }
                    }
                }
            }
        }

        return new ArrayList<>(readableZones);
    }


    /**
     * Determine if the user is an instance owner based on the classifications and maintainers.
     *
     * @param userId identifier of user
     * @param classifications list of classifications from entity
     * @param maintainers list of maintainers for the entity
     * @param repositoryHelper helper object to access repository services
     * @return list of additional groups the user should be added to based on their relationship with the instance.
     */
    List<String> getInstanceBasedGroups(String               userId,
                                        List<Classification> classifications,
                                        List<String>         maintainers,
                                        OMRSRepositoryHelper repositoryHelper)
    {
        List<String> instanceBasedLists = new ArrayList<>();

        /*
         * The userId is a special group name for private content.
         */
        instanceBasedLists.add(userId);

        if (isUserAnOwner(userId, classifications, repositoryHelper))
        {
            instanceBasedLists.add(instanceOwnersGroup);
        }

        if (maintainers != null)
        {
            if (maintainers.contains(userId))
            {
                instanceBasedLists.add(existingMaintainersGroup);
            }
            else
            {
                instanceBasedLists.add(newMaintainersGroup);
            }
        }

        return instanceBasedLists;
    }


    /**
     * Validate that the user is an owner of the entity.  If no ownership classification is assigned to the element then
     * it has no owners, and so the user is not one.  If there is an ownership classification that does not list
     * any userIds then everyone is an owner.
     *
     * @param userId user id
     * @param classifications list of classifications
     * @param repositoryHelper repository helper
     * @return true if the element has ownership and either it names this user, or it does not name any users
     */
    private boolean isUserAnOwner(String               userId,
                                  List<Classification> classifications,
                                  OMRSRepositoryHelper repositoryHelper)
    {
        final String methodName = "isUserAnOwner";

        if (classifications != null)
        {
            for (Classification classification : classifications)
            {
                if (classification.getName().equals(OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName))
                {
                    List<String> owners = repositoryHelper.getStringArrayProperty(connectorName,
                                                                                  OpenMetadataProperty.USER_IDS.name,
                                                                                  classification.getProperties(),
                                                                                  methodName);

                    return (owners == null) || (owners.isEmpty()) || (owners.contains(userId));
                }
            }
        }

        return false;
    }


    /**
     * Tests for whether a specific user should have the right to create an element.
     *
     * @param userId identifier of user
     * @param entityTypeGUID unique identifier of the type of entity to create
     * @param entityTypeName unique name of the type of entity to create
     * @param newProperties properties for new entity
     * @param classifications classifications for new entity
     * @param instanceStatus status for new entity
     * @param repositoryHelper manipulates repository service objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementCreate(String                         userId,
                                             String                         entityTypeGUID,
                                             String                         entityTypeName,
                                             InstanceProperties             newProperties,
                                             List<Classification>           classifications,
                                             InstanceStatus                 instanceStatus,
                                             OMRSRepositoryHelper           repositoryHelper,
                                             String                         serviceName,
                                             String                         methodName) throws UserNotAuthorizedException,
                                                                                               InvalidParameterException,
                                                                                               PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (validateZoneAccess(userId,
                               classifications,
                               AccessOperation.CREATE,
                               Collections.singletonList(userId),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedInstanceCreate(userId, entityTypeGUID, methodName);
    }


    /**
     * Tests for whether a specific user should have read access to a specific element and its contents.
     *
     * @param userId calling user
     * @param requestedEntity entity requested by the caller
     * @param isExplicitGetRequest is this entity requested explicitly
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementRead(String               userId,
                                           EntityDetail         requestedEntity,
                                           boolean              isExplicitGetRequest,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName,
                                           String               methodName) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException
    {
        if (validateZoneAccess(userId,
                               requestedEntity.getClassifications(),
                               AccessOperation.READ,
                               requestedEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        if (isExplicitGetRequest)
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.READ.getName(),
                                           requestedEntity.getGUID(),
                                           requestedEntity.getType().getTypeDefName(),
                                           methodName);
        }
        else
        {
            throwFilteredElement(userId,
                                 AccessOperation.READ.getName(),
                                 requestedEntity.getGUID(),
                                 methodName);
        }
    }


    /**
     * Tests for whether a specific user should have read access to a specific element and its contents.
     *
     * @param userId calling user
     * @param anchorEntity entity for the anchor (if extracted - may be null)
     * @param requestedEntity entity requested by the caller
     * @param isExplicitGetRequest is this entity requested explicitly
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorMemberRead(String               userId,
                                                EntityDetail         anchorEntity,
                                                EntityDetail         requestedEntity,
                                                boolean              isExplicitGetRequest,
                                                OMRSRepositoryHelper repositoryHelper,
                                                String               serviceName,
                                                String               methodName) throws UserNotAuthorizedException,
                                                                                        InvalidParameterException,
                                                                                        PropertyServerException
    {
        if (repositoryHelper.getClassificationProperties(serviceName,
                                                         requestedEntity.getClassifications(),
                                                         OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                         methodName) != null)
        {
            if (validateZoneAccess(userId,
                                   requestedEntity.getClassifications(),
                                   AccessOperation.READ,
                                   requestedEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            if (isExplicitGetRequest)
            {
                throwUnauthorizedElementAccess(userId,
                                               AccessOperation.READ.getName(),
                                               requestedEntity.getGUID(),
                                               requestedEntity.getType().getTypeDefName(),
                                               methodName);
            }
            else
            {
                throwFilteredElement(userId,
                                     AccessOperation.READ.getName(),
                                     requestedEntity.getGUID(),
                                     methodName);
            }
        }
        else
        {
            if (validateZoneAccess(userId,
                                   anchorEntity.getClassifications(),
                                   AccessOperation.READ,
                                   requestedEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            /*
             * As for an element refused on its own zones: an explicit read is refused, naming the anchor, while
             * a search result is filtered out.  The anchor's refusal used to be reported for search results
             * too, so every member of a secured anchor that a search came across was logged as an unauthorized
             * access attempt.
             */
            if (isExplicitGetRequest)
            {
                throwUnauthorizedAnchorAccess(userId,
                                              AccessOperation.READ.getName(),
                                              anchorEntity.getType().getTypeDefName(),
                                              anchorEntity.getGUID(),
                                              methodName);
            }
            else
            {
                throwFilteredElement(userId,
                                     AccessOperation.READ.getName(),
                                     requestedEntity.getGUID(),
                                     methodName);
            }
        }
    }


    /**
     * Tests for whether a specific user should have the right to retrieve the previous versions of an element, or of its
     * classifications.  The user has already been checked to be able to read the current version.
     *
     * @param userId identifier of user
     * @param requestedEntity element whose history is requested
     * @param anchorEntity anchor of the requested entity - this may be the requested entity itself, or null if it is unanchored
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException the element is invisible to the requesting user
     * @throws UserNotAuthorizedException the user is not authorized to retrieve the history of this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    @Override
    public void validateUserForElementHistoryRead(String               userId,
                                                  EntityDetail         requestedEntity,
                                                  EntityDetail         anchorEntity,
                                                  OMRSRepositoryHelper repositoryHelper,
                                                  String               serviceName,
                                                  String               methodName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
        this.validateGoverningZoneAccess(userId, requestedEntity, anchorEntity, AccessOperation.HISTORY_READ, repositoryHelper, serviceName, methodName);
    }


    /**
     * Tests for whether a specific user should have the right to update the properties of an element.
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param newEntityProperties new properties
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementDetailUpdate(String               userId,
                                                   EntityDetail         originalEntity,
                                                   InstanceProperties   newEntityProperties,
                                                   OMRSRepositoryHelper repositoryHelper,
                                                   String               serviceName,
                                                   String               methodName) throws UserNotAuthorizedException,
                                                                                           InvalidParameterException,
                                                                                           PropertyServerException
    {
        if (validateZoneAccess(userId,
                               originalEntity.getClassifications(),
                               AccessOperation.UPDATE_PROPERTIES,
                               originalEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.UPDATE_PROPERTIES.getName(),
                                       originalEntity.getGUID(),
                                       originalEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to update the properties of an element.
     *
     * @param userId           identifier of user
     * @param originalEntity   original entity details
     * @param newEntityProperties        new properties, including the new status
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementStatusUpdate(String               userId,
                                                   EntityDetail         originalEntity,
                                                   InstanceProperties   newEntityProperties,
                                                   OMRSRepositoryHelper repositoryHelper,
                                                   String               serviceName,
                                                   String               methodName) throws UserNotAuthorizedException,
                                                                                           InvalidParameterException,
                                                                                           PropertyServerException
    {
        if (validateZoneAccess(userId,
                               originalEntity.getClassifications(),
                               AccessOperation.UPDATE_STATUS,
                               originalEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.UPDATE_STATUS.getName(),
                                       originalEntity.getGUID(),
                                       originalEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to link unanchored elements to this element
     *
     * @param userId           identifier of user
     * @param startingEntity   end 1 details
     * @param attachingEntity  end 1 details
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementAttach(String               userId,
                                             EntityDetail         startingEntity,
                                             EntityDetail         attachingEntity,
                                             String               relationshipName,
                                             OMRSRepositoryHelper repositoryHelper,
                                             String               serviceName,
                                             String               methodName) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
        if (! validateZoneAccess(userId,
                                 startingEntity.getClassifications(),
                                 AccessOperation.ATTACH,
                                 startingEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.ATTACH.getName(),
                                           startingEntity.getGUID(),
                                           startingEntity.getType().getTypeDefName(),
                                           methodName);
        }

        if (! validateZoneAccess(userId,
                                 attachingEntity.getClassifications(),
                                 AccessOperation.ATTACH,
                                 attachingEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.ATTACH.getName(),
                                           attachingEntity.getGUID(),
                                           attachingEntity.getType().getTypeDefName(),
                                           methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to link another element to this one.  This element is not changed by
     * the request - for example, it is being added to a collection.  As with a read, the element's
     * own zones are used if it has any, otherwise its anchor's zones are used.
     *
     * @param userId           identifier of user
     * @param requestedEntity  element that is being linked to
     * @param anchorEntity     anchor of the requested entity - this may be the requested entity itself, or null if it is unanchored
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementAttachTo(String               userId,
                                               EntityDetail         requestedEntity,
                                               EntityDetail         anchorEntity,
                                               String               relationshipName,
                                               OMRSRepositoryHelper repositoryHelper,
                                               String               serviceName,
                                               String               methodName) throws UserNotAuthorizedException,
                                                                                       InvalidParameterException,
                                                                                       PropertyServerException
    {
        this.validateGoverningZoneAccess(userId, requestedEntity, anchorEntity, AccessOperation.ATTACH_TO, repositoryHelper, serviceName, methodName);
    }


    /**
     * Check a request on an element that needs a single decision.  The element's own zones are used if it has any, otherwise its
     * anchor's zones are used.
     *
     * @param userId           identifier of user
     * @param requestedEntity  element that the request is for
     * @param anchorEntity     anchor of the requested entity - this may be the requested entity itself, or null if it is unanchored
     * @param operation        operation needed for the request
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  the element is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    private void validateGoverningZoneAccess(String               userId,
                                             EntityDetail         requestedEntity,
                                             EntityDetail         anchorEntity,
                                             AccessOperation      operation,
                                             OMRSRepositoryHelper repositoryHelper,
                                             String               serviceName,
                                             String               methodName) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
        if ((anchorEntity == null) ||
                (repositoryHelper.getClassificationProperties(serviceName,
                                                              requestedEntity.getClassifications(),
                                                              OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                              methodName) != null))
        {
            if (! validateZoneAccess(userId,
                                     requestedEntity.getClassifications(),
                                     operation,
                                     requestedEntity.getMaintainedBy(),
                                     repositoryHelper,
                                     serviceName,
                                     methodName))
            {
                throwUnauthorizedElementAccess(userId,
                                               operation.getName(),
                                               requestedEntity.getGUID(),
                                               requestedEntity.getType().getTypeDefName(),
                                               methodName);
            }
        }
        else if (! validateZoneAccess(userId,
                                      anchorEntity.getClassifications(),
                                      operation,
                                      requestedEntity.getMaintainedBy(),
                                      repositoryHelper,
                                      serviceName,
                                      methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          operation.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to link unanchored elements to this element
     *
     * @param userId           identifier of user
     * @param startingEntity   end 1 details
     * @param detachingEntity  end 2 details
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementDetach(String               userId,
                                             EntityDetail         startingEntity,
                                             EntityDetail         detachingEntity,
                                             String               relationshipName,
                                             OMRSRepositoryHelper repositoryHelper,
                                             String               serviceName,
                                             String               methodName) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
        if (! validateZoneAccess(userId,
                                 startingEntity.getClassifications(),
                                 AccessOperation.DETACH,
                                 startingEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.DETACH.getName(),
                                           startingEntity.getGUID(),
                                           startingEntity.getType().getTypeDefName(),
                                           methodName);
        }

        if (! validateZoneAccess(userId,
                                 detachingEntity.getClassifications(),
                                 AccessOperation.DETACH,
                                 detachingEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.DETACH.getName(),
                                           detachingEntity.getGUID(),
                                           detachingEntity.getType().getTypeDefName(),
                                           methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to attach feedback - such as comments,
     * ratings, tags and likes, to the element.
     *
     * @param userId           identifier of user
     * @param originalEntity   original entity details
     * @param feedbackEntity   feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementAddFeedback(String               userId,
                                                  EntityDetail         originalEntity,
                                                  EntityDetail         feedbackEntity,
                                                  OMRSRepositoryHelper repositoryHelper,
                                                  String               serviceName,
                                                  String               methodName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
        if (! validateZoneAccess(userId,
                                 originalEntity.getClassifications(),
                                 AccessOperation.ADD_FEEDBACK,
                                 originalEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedAddFeedback(userId, originalEntity.getGUID(), methodName);
        }

        if (! validateZoneAccess(userId,
                                 feedbackEntity.getClassifications(),
                                 AccessOperation.READ,
                                 feedbackEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.READ.getName(),
                                           feedbackEntity.getGUID(),
                                           feedbackEntity.getType().getTypeDefName(),
                                           methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to detach feedback - such as comments,
     * ratings, tags, and likes, to the element.
     *
     * @param userId           identifier of user
     * @param originalEntity   original entity details
     * @param feedbackEntity   feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementDeleteFeedback(String               userId,
                                                     EntityDetail         originalEntity,
                                                     EntityDetail         feedbackEntity,
                                                     OMRSRepositoryHelper repositoryHelper,
                                                     String               serviceName,
                                                     String               methodName) throws UserNotAuthorizedException,
                                                                                             InvalidParameterException,
                                                                                             PropertyServerException
    {
        if (! validateZoneAccess(userId,
                                 originalEntity.getClassifications(),
                                 AccessOperation.DELETE_FEEDBACK,
                                 originalEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.DELETE_FEEDBACK.getName(),
                                           originalEntity.getGUID(),
                                           originalEntity.getType().getTypeDefName(),
                                           methodName);
        }

        if (! validateZoneAccess(userId,
                                 feedbackEntity.getClassifications(),
                                 AccessOperation.READ,
                                 feedbackEntity.getMaintainedBy(),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.READ.getName(),
                                           feedbackEntity.getGUID(),
                                           feedbackEntity.getType().getTypeDefName(),
                                           methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to add or update a classification on this element.
     *
     * @param userId             identifier of user
     * @param originalEntity     original entity details
     * @param classificationName name of the classification
     * @param classificationProperties new properties
     * @param repositoryHelper   helper for OMRS objects
     * @param serviceName        calling service
     * @param methodName         calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementClassify(String               userId,
                                               EntityDetail         originalEntity,
                                               String               classificationName,
                                               InstanceProperties   classificationProperties,
                                               OMRSRepositoryHelper repositoryHelper,
                                               String               serviceName,
                                               String               methodName) throws UserNotAuthorizedException,
                                                                                       InvalidParameterException,
                                                                                       PropertyServerException
    {
        if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classificationName))
        {
            if (validateZoneAccess(userId,
                                   originalEntity.getClassifications(),
                                   AccessOperation.PUBLISH,
                                   originalEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            List<String> originalZones = this.getZoneMembership(originalEntity.getClassifications(),
                                                                repositoryHelper,
                                                                serviceName,
                                                                methodName);
            List<String> newZones = repositoryHelper.getStringArrayProperty(serviceName,
                                                                            OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                            classificationProperties,
                                                                            methodName);

            throwUnauthorizedZoneChange(userId, originalEntity.getGUID(), originalZones, newZones, methodName);
        }
        else
        {
            if (validateZoneAccess(userId,
                                   originalEntity.getClassifications(),
                                   AccessOperation.CLASSIFY,
                                   originalEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.CLASSIFY.getName(),
                                           originalEntity.getGUID(),
                                           originalEntity.getType().getTypeDefName(),
                                           methodName);
        }
    }


    /**
     * Extract the zone membership from an entity's classifications.
     *
     * @param classifications  classifications from entity
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @return list of zones or null if no zones
     */
    private List<String> getZoneMembership(List<Classification> classifications,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName,
                                           String               methodName)
    {
        InstanceProperties classificationProperties = repositoryHelper.getClassificationProperties(serviceName,
                                                                                                   classifications,
                                                                                                   OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                                                                   methodName);

        return repositoryHelper.getStringArrayProperty(serviceName,
                                                       OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                       classificationProperties,
                                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to remove a classification from this element
     *
     * @param userId             identifier of user
     * @param originalEntity     original entity details
     * @param classificationName name of the classification
     * @param repositoryHelper   helper for OMRS objects
     * @param serviceName        calling service
     * @param methodName         calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementDeclassify(String               userId,
                                                 EntityDetail         originalEntity,
                                                 String               classificationName,
                                                 OMRSRepositoryHelper repositoryHelper,
                                                 String               serviceName,
                                                 String               methodName) throws UserNotAuthorizedException,
                                                                                         InvalidParameterException,
                                                                                         PropertyServerException
    {
        if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classificationName))
        {
            if (validateZoneAccess(userId,
                                   originalEntity.getClassifications(),
                                   AccessOperation.PUBLISH,
                                   originalEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            List<String> originalZones = this.getZoneMembership(originalEntity.getClassifications(),
                                                                repositoryHelper,
                                                                serviceName,
                                                                methodName);
            List<String> newZones = new ArrayList<>();

            throwUnauthorizedZoneChange(userId, originalEntity.getGUID(), originalZones, newZones, methodName);
        }
        else
        {
            if (validateZoneAccess(userId,
                                   originalEntity.getClassifications(),
                                   AccessOperation.DECLASSIFY,
                                   originalEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            throwUnauthorizedElementAccess(userId,
                                           AccessOperation.DECLASSIFY.getName(),
                                           originalEntity.getGUID(),
                                           originalEntity.getType().getTypeDefName(),
                                           methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to create a new element that is anchored to this anchor.
     *
     * @param userId identifier of user
     * @param anchorEntity element details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorMemberCreate(String               userId,
                                                  EntityDetail         anchorEntity,
                                                  OMRSRepositoryHelper repositoryHelper,
                                                  String               serviceName,
                                                  String               methodName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (validateZoneAccess(userId,
                               anchorEntity.getClassifications(),
                               AccessOperation.ADD_TO_ANCHOR,
                               Collections.singletonList(userId),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedAnchorAccess(userId,
                                      AccessOperation.ADD_TO_ANCHOR.getName(),
                                      anchorEntity.getType().getTypeDefName(),
                                      anchorEntity.getGUID(),
                                      methodName);
    }


    /**
     * Tests for whether a specific user should have the right to update elements attached directly
     * to an anchor.  These updates could be to their properties,
     * classifications, and relationships.
     *
     * @param userId identifier of user
     * @param anchorEntity element details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorMemberUpdate(String               userId,
                                                  EntityDetail         anchorEntity,
                                                  OMRSRepositoryHelper repositoryHelper,
                                                  String               serviceName,
                                                  String               methodName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (validateZoneAccess(userId,
                               anchorEntity.getClassifications(),
                               AccessOperation.UPDATE_PROPERTIES,
                               Collections.singletonList(userId),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedAnchorAccess(userId,
                                      AccessOperation.UPDATE_PROPERTIES.getName(),
                                      anchorEntity.getType().getTypeDefName(),
                                      anchorEntity.getGUID(),
                                      methodName);
    }


    /**
     * Tests for whether a specific user should have the right to update the status of an element that belongs to an anchor.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorMemberStatusUpdate(String               userId,
                                                        EntityDetail         anchorEntity,
                                                        EntityDetail         originalEntity,
                                                        InstanceProperties   newEntityProperties,
                                                        OMRSRepositoryHelper repositoryHelper,
                                                        String               serviceName,
                                                        String               methodName) throws UserNotAuthorizedException,
                                                                                                InvalidParameterException,
                                                                                                PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (validateZoneAccess(userId,
                               anchorEntity.getClassifications(),
                               AccessOperation.UPDATE_STATUS,
                               Collections.singletonList(userId),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedAnchorAccess(userId,
                                      AccessOperation.UPDATE_STATUS.getName(),
                                      anchorEntity.getType().getTypeDefName(),
                                      anchorEntity.getGUID(),
                                      methodName);
    }


    /**
     * Tests for whether a specific user should have the right to link unanchored  elements
     *
     * @param userId           identifier of user
     * @param anchorEntity     anchor details
     * @param attachingEntity  new element
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorAttach(String               userId,
                                            EntityDetail         anchorEntity,
                                            EntityDetail         attachingEntity,
                                            String               relationshipName,
                                            OMRSRepositoryHelper repositoryHelper,
                                            String               serviceName,
                                            String               methodName) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (! validateZoneAccess(userId,
                               anchorEntity.getClassifications(),
                               AccessOperation.ATTACH,
                               Collections.singletonList(userId),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.ATTACH.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }

        if (validateZoneAccess(userId,
                               attachingEntity.getClassifications(),
                               AccessOperation.READ,
                               attachingEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.READ.getName(),
                                       attachingEntity.getGUID(),
                                       attachingEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to unlink anchored elements
     *
     * @param userId           identifier of user
     * @param anchorEntity     anchor details
     * @param detachingEntity  obsolete element
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorDetach(String               userId,
                                            EntityDetail         anchorEntity,
                                            EntityDetail         detachingEntity,
                                            String               relationshipName,
                                            OMRSRepositoryHelper repositoryHelper,
                                            String               serviceName,
                                            String               methodName) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (! validateZoneAccess(userId,
                                 anchorEntity.getClassifications(),
                                 AccessOperation.DETACH,
                                 Collections.singletonList(userId),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.DETACH.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }

        if (validateZoneAccess(userId,
                               detachingEntity.getClassifications(),
                               AccessOperation.READ,
                               detachingEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.READ.getName(),
                                       detachingEntity.getGUID(),
                                       detachingEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to attach feedback - such as comments,
     * ratings, tags, and likes, to the anchor or member element.
     *
     * @param userId           identifier of user
     * @param anchorEntity     anchor details
     * @param feedbackEntity   feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorAddFeedback(String               userId,
                                                 EntityDetail         anchorEntity,
                                                 EntityDetail         feedbackEntity,
                                                 OMRSRepositoryHelper repositoryHelper,
                                                 String               serviceName,
                                                 String               methodName) throws UserNotAuthorizedException,
                                                                                         InvalidParameterException,
                                                                                         PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (! validateZoneAccess(userId,
                                 anchorEntity.getClassifications(),
                                 AccessOperation.ADD_FEEDBACK,
                                 Collections.singletonList(userId),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.ADD_FEEDBACK.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }

        if (validateZoneAccess(userId,
                               feedbackEntity.getClassifications(),
                               AccessOperation.READ,
                               feedbackEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.READ.getName(),
                                       feedbackEntity.getGUID(),
                                       feedbackEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to detach feedback - such as comments,
     * ratings, tag,s and likes, to the anchor or member element.
     *
     * @param userId           identifier of user
     * @param anchorEntity     anchor details
     * @param feedbackEntity   feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorDeleteFeedback(String               userId,
                                                    EntityDetail         anchorEntity,
                                                    EntityDetail         feedbackEntity,
                                                    OMRSRepositoryHelper repositoryHelper,
                                                    String               serviceName,
                                                    String               methodName) throws UserNotAuthorizedException,
                                                                                            InvalidParameterException,
                                                                                            PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (! validateZoneAccess(userId,
                                 anchorEntity.getClassifications(),
                                 AccessOperation.DELETE_FEEDBACK,
                                 Collections.singletonList(userId),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.DELETE_FEEDBACK.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }

        if (validateZoneAccess(userId,
                               feedbackEntity.getClassifications(),
                               AccessOperation.READ,
                               feedbackEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.READ.getName(),
                                       feedbackEntity.getGUID(),
                                       feedbackEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to add or update a classification on this anchor or member element.
     *
     * @param userId                   identifier of user
     * @param anchorEntity             anchor details
     * @param classificationName       name of the classification
     * @param classificationProperties new properties
     * @param repositoryHelper         helper for OMRS objects
     * @param serviceName              calling service
     * @param methodName               calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorClassify(String               userId,
                                              EntityDetail         anchorEntity,
                                              String               classificationName,
                                              InstanceProperties   classificationProperties,
                                              OMRSRepositoryHelper repositoryHelper,
                                              String               serviceName,
                                              String               methodName) throws UserNotAuthorizedException,
                                                                                      InvalidParameterException,
                                                                                      PropertyServerException
    {
        if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classificationName))
        {
            if (validateZoneAccess(userId,
                                   anchorEntity.getClassifications(),
                                   AccessOperation.PUBLISH,
                                   anchorEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            List<String> originalZones = this.getZoneMembership(anchorEntity.getClassifications(),
                                                                repositoryHelper,
                                                                serviceName,
                                                                methodName);
            List<String> newZones = repositoryHelper.getStringArrayProperty(serviceName,
                                                                            OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                            classificationProperties,
                                                                            methodName);

            throwUnauthorizedZoneChange(userId, anchorEntity.getGUID(), originalZones, newZones, methodName);
        }
        else
        {
            if (validateZoneAccess(userId,
                                   anchorEntity.getClassifications(),
                                   AccessOperation.CLASSIFY,
                                   anchorEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            throwUnauthorizedAnchorAccess(userId,
                                           AccessOperation.CLASSIFY.getName(),
                                           anchorEntity.getType().getTypeDefName(),
                                           anchorEntity.getGUID(),
                                           methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to remove a classification from this anchor or member element
     *
     * @param userId             identifier of user
     * @param anchorEntity       anchor details
     * @param classificationName name of the classification
     * @param repositoryHelper   helper for OMRS objects
     * @param serviceName        calling service
     * @param methodName         calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorDeclassify(String               userId,
                                                EntityDetail         anchorEntity,
                                                String               classificationName,
                                                OMRSRepositoryHelper repositoryHelper,
                                                String               serviceName,
                                                String               methodName) throws UserNotAuthorizedException,
                                                                                        InvalidParameterException,
                                                                                        PropertyServerException
    {
        if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classificationName))
        {
            if (validateZoneAccess(userId,
                                   anchorEntity.getClassifications(),
                                   AccessOperation.PUBLISH,
                                   anchorEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            List<String> originalZones = this.getZoneMembership(anchorEntity.getClassifications(),
                                                                repositoryHelper,
                                                                serviceName,
                                                                methodName);
            List<String> newZones = new ArrayList<>();

            throwUnauthorizedZoneChange(userId, anchorEntity.getGUID(), originalZones, newZones, methodName);
        }
        else
        {
            if (validateZoneAccess(userId,
                                   anchorEntity.getClassifications(),
                                   AccessOperation.DECLASSIFY,
                                   anchorEntity.getMaintainedBy(),
                                   repositoryHelper,
                                   serviceName,
                                   methodName))
            {
                return;
            }

            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.DECLASSIFY.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }
    }


    /**
     * Tests for whether a specific user should have the right to delete an element and all of its contents.
     *
     * @param userId identifier of user
     * @param obsoleteEntity original element details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorMemberDelete(String               userId,
                                                  EntityDetail         anchorEntity,
                                                  EntityDetail         obsoleteEntity,
                                                  OMRSRepositoryHelper repositoryHelper,
                                                  String               serviceName,
                                                  String               methodName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (! validateZoneAccess(userId,
                                 anchorEntity.getClassifications(),
                                 AccessOperation.DELETE_FROM_ANCHOR,
                                 Collections.singletonList(userId),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.DELETE_FROM_ANCHOR.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }

        if (validateZoneAccess(userId,
                               obsoleteEntity.getClassifications(),
                               AccessOperation.READ,
                               obsoleteEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.READ.getName(),
                                       obsoleteEntity.getGUID(),
                                       obsoleteEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to delete an element and all of its contents.
     *
     * @param userId identifier of user
     * @param entity original element details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForElementDelete(String               userId,
                                             EntityDetail         entity,
                                             OMRSRepositoryHelper repositoryHelper,
                                             String               serviceName,
                                             String               methodName) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
        if (validateZoneAccess(userId,
                               entity.getClassifications(),
                               AccessOperation.DELETE,
                               entity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.DELETE.getName(),
                                       entity.getGUID(),
                                       entity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Tests for whether a specific user should have the right to attach a new anchored element.
     *
     * @param userId           identifier of user
     * @param anchorEntity     anchor details
     * @param newMemberEntity  feedback element
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName      calling service
     * @param methodName       calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void validateUserForAnchorMemberAdd(String               userId,
                                               EntityDetail         anchorEntity,
                                               EntityDetail         newMemberEntity,
                                               String               relationshipName,
                                               OMRSRepositoryHelper repositoryHelper,
                                               String               serviceName,
                                               String               methodName) throws UserNotAuthorizedException,
                                                                                       InvalidParameterException,
                                                                                       PropertyServerException
    {
        /*
         * Check to see if there is a control for the operation
         */
        if (! validateZoneAccess(userId,
                                 anchorEntity.getClassifications(),
                                 AccessOperation.ADD_TO_ANCHOR,
                                 Collections.singletonList(userId),
                                 repositoryHelper,
                                 serviceName,
                                 methodName))
        {
            throwUnauthorizedAnchorAccess(userId,
                                          AccessOperation.ADD_TO_ANCHOR.getName(),
                                          anchorEntity.getType().getTypeDefName(),
                                          anchorEntity.getGUID(),
                                          methodName);
        }

        if (validateZoneAccess(userId,
                               newMemberEntity.getClassifications(),
                               AccessOperation.READ,
                               newMemberEntity.getMaintainedBy(),
                               repositoryHelper,
                               serviceName,
                               methodName))
        {
            return;
        }

        throwUnauthorizedElementAccess(userId,
                                       AccessOperation.READ.getName(),
                                       newMemberEntity.getGUID(),
                                       newMemberEntity.getType().getTypeDefName(),
                                       methodName);
    }


    /**
     * Use the security connector to make a choice on which connection to supply to the requesting user.
     * If the caller asked for a connection by name, the name is supplied to help with the choice.  The default is to
     * return the connection with a matching connectionName property in its ResourceConnection relationship.  A
     * name that does not match is not an error: the choice is then made as if no name was supplied.
     *
     * @param userId calling userId
     * @param assetEntity associated asset - may be null
     * @param connectionName optional name of the requested connection - may be null
     * @param connectionEntities list of retrieved connections
     * @param connectionRelationships ResourceConnection relationships that link the asset to its connections - null if
     *                                there is no more than one connection
     * @param repositoryHelper for working with OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @return single connection entity, or null
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public EntityDetail selectConnection(String               userId,
                                         EntityDetail         assetEntity,
                                         String               connectionName,
                                         List<EntityDetail>   connectionEntities,
                                         List<Relationship>   connectionRelationships,
                                         OMRSRepositoryHelper repositoryHelper,
                                         String               serviceName,
                                         String               methodName) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException
    {
        UserNotAuthorizedException caughtException = null;
        List<EntityDetail>         visibleConnections = new ArrayList<>();

        if ((connectionEntities != null) && (! connectionEntities.isEmpty()))
        {
            for (EntityDetail connection : connectionEntities)
            {
                if (connection != null)
                {
                    try
                    {
                        validateUserForElementRead(userId, connection, true, repositoryHelper, serviceName, methodName);
                        visibleConnections.add(connection);
                    }
                    catch (UserNotAuthorizedException error)
                    {
                        caughtException = error;
                    }
                }
            }
        }

        if (visibleConnections.isEmpty())
        {
            if (caughtException != null)
            {
                throw caughtException;
            }

            return null;
        }

        return ResourceConnectionSelector.selectConnection(connectionName,
                                                           visibleConnections,
                                                           connectionRelationships,
                                                           repositoryHelper,
                                                           serviceName,
                                                           methodName);
    }


    /*
     * =========================================================================================================
     * Type security
     *
     * Any valid user can see the types but only the metadata architects can change them.
     * The logic returns if valid access; otherwise it calls the superclass to throw the
     * user not authorized exception.
     */

    /**
     * Tests for whether a specific user should have the right to create a type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param typeDef type details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeCreate(String  userId,
                                           String  metadataCollectionName,
                                           TypeDef typeDef) throws UserNotAuthorizedException,
                                                                   InvalidParameterException,
                                                                   PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to create a type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param attributeTypeDef type details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeCreate(String           userId,
                                           String           metadataCollectionName,
                                           AttributeTypeDef attributeTypeDef) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have read access to a specific type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param typeDef type details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeRead(String     userId,
                                         String     metadataCollectionName,
                                         TypeDef    typeDef) throws UserNotAuthorizedException,
                                                                    InvalidParameterException,
                                                                    PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have read access to a specific type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param attributeTypeDef type details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeRead(String           userId,
                                         String           metadataCollectionName,
                                         AttributeTypeDef attributeTypeDef) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to update a typeDef within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param typeDef current typeDef details
     * @param patch proposed changes to type
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeUpdate(String       userId,
                                           String       metadataCollectionName,
                                           TypeDef      typeDef,
                                           TypeDefPatch patch) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to delete a type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param typeDef type details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeDelete(String     userId,
                                           String     metadataCollectionName,
                                           TypeDef    typeDef) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {

    }


    /**
     * Tests for whether a specific user should have the right to delete a type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param attributeTypeDef type details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeDelete(String              userId,
                                           String              metadataCollectionName,
                                           AttributeTypeDef    attributeTypeDef) throws UserNotAuthorizedException,
                                                                                        InvalidParameterException,
                                                                                        PropertyServerException
    {
    }




    /**
     * Tests for whether a specific user should have the right to change the identifiers for a type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param originalTypeDef type details
     * @param newTypeDefGUID the new identifier for the type.
     * @param newTypeDefName new name for this type.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeReIdentify(String  userId,
                                               String  metadataCollectionName,
                                               TypeDef originalTypeDef,
                                               String  newTypeDefGUID,
                                               String  newTypeDefName) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the identifiers for a type within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param originalAttributeTypeDef type details
     * @param newTypeDefGUID the new identifier for the type.
     * @param newTypeDefName new name for this type.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForTypeReIdentify(String           userId,
                                               String           metadataCollectionName,
                                               AttributeTypeDef originalAttributeTypeDef,
                                               String           newTypeDefGUID,
                                               String           newTypeDefName) throws UserNotAuthorizedException,
                                                                                       InvalidParameterException,
                                                                                       PropertyServerException
    {
    }


    /*
     * =========================================================================================================
     * Instance Security
     *
     * No specific security checks are made when instances are written and retrieved from the local repository.
     * The methods override the super class that throws a UserNotAuthorizedException on all access/update
     * requests.
     */

    /**
     * Tests for whether a specific user should have the right to create an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param entityTypeGUID unique identifier (guid) for the new entity's type.
     * @param initialProperties initial list of properties for the new entity null means no properties.
     * @param initialClassifications initial list of classifications for the new entity null means no classifications.
     * @param initialStatus initial status typically DRAFT, PREPARED or ACTIVE.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityCreate(String                     userId,
                                             String                     metadataCollectionName,
                                             String                     entityTypeGUID,
                                             InstanceProperties         initialProperties,
                                             List<Classification>       initialClassifications,
                                             InstanceStatus             initialStatus) throws UserNotAuthorizedException,
                                                                                              InvalidParameterException,
                                                                                              PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have read access to a specific instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @return entity to return (maybe altered by the connector)
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public EntityDetail  validateUserForEntityRead(String       userId,
                                                   String       metadataCollectionName,
                                                   EntityDetail instance) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException
    {
        return instance;
    }


    /**
     * Tests for whether a specific user should have read access to a specific instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntitySummaryRead(String        userId,
                                                  String        metadataCollectionName,
                                                  EntitySummary instance) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have read access to a specific instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityProxyRead(String      userId,
                                                String      metadataCollectionName,
                                                EntityProxy instance) throws UserNotAuthorizedException,
                                                                             InvalidParameterException,
                                                                             PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to update an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityUpdate(String          userId,
                                             String          metadataCollectionName,
                                             EntityDetail    instance) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to add a classification to an entity instance
     * within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param classificationName String name for the classification.
     * @param properties list of properties for the classification.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityClassificationAdd(String               userId,
                                                        String               metadataCollectionName,
                                                        EntitySummary        instance,
                                                        String               classificationName,
                                                        InstanceProperties   properties) throws UserNotAuthorizedException,
                                                                                                InvalidParameterException,
                                                                                                PropertyServerException
    {
    }


     /**
     * Tests for whether a specific user should have the right to update the classification for an entity instance
     * within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param classificationName String name for the classification.
     * @param properties list of properties for the classification.
      * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
      * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
      * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityClassificationUpdate(String               userId,
                                                           String               metadataCollectionName,
                                                           EntitySummary        instance,
                                                           String               classificationName,
                                                           InstanceProperties   properties) throws UserNotAuthorizedException,
                                                                                                   InvalidParameterException,
                                                                                                   PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to delete a classification from an entity instance
     * within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param classificationName String name for the classification.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityClassificationDelete(String               userId,
                                                           String               metadataCollectionName,
                                                           EntitySummary        instance,
                                                           String               classificationName) throws UserNotAuthorizedException,
                                                                                                           InvalidParameterException,
                                                                                                           PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to delete an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityDelete(String       userId,
                                             String       metadataCollectionName,
                                             EntityDetail instance) throws UserNotAuthorizedException,
                                                                           InvalidParameterException,
                                                                           PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to restore an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param deletedEntityGUID String unique identifier (guid) for the entity.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityRestore(String       userId,
                                              String       metadataCollectionName,
                                              String       deletedEntityGUID) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the guid on an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param newGUID the new guid for the instance.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityReIdentification(String       userId,
                                                       String       metadataCollectionName,
                                                       EntityDetail instance,
                                                       String       newGUID) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the type name of an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param newTypeDefSummary details of this instance's new TypeDef.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityReTyping(String         userId,
                                               String         metadataCollectionName,
                                               EntityDetail   instance,
                                               TypeDefSummary newTypeDefSummary) throws UserNotAuthorizedException,
                                                                                        InvalidParameterException,
                                                                                        PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the home of an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository.
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForEntityReHoming(String         userId,
                                               String         metadataCollectionName,
                                               EntityDetail   instance,
                                               String         newHomeMetadataCollectionId,
                                               String         newHomeMetadataCollectionName) throws UserNotAuthorizedException,
                                                                                                    InvalidParameterException,
                                                                                                    PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to create an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param relationshipTypeGUID unique identifier (guid) for the new relationship's type.
     * @param initialProperties initial list of properties for the new entity null means no properties.
     * @param entityOneSummary the unique identifier of one of the entities that the relationship is connecting together.
     * @param entityTwoSummary the unique identifier of the other entity that the relationship is connecting together.
     * @param initialStatus initial status typically DRAFT, PREPARED or ACTIVE.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipCreate(String               userId,
                                                   String               metadataCollectionName,
                                                   String               relationshipTypeGUID,
                                                   InstanceProperties   initialProperties,
                                                   EntitySummary        entityOneSummary,
                                                   EntitySummary        entityTwoSummary,
                                                   InstanceStatus       initialStatus) throws UserNotAuthorizedException,
                                                                                              InvalidParameterException,
                                                                                              PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have read access to a specific instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @return relationship to return (maybe altered by the connector)
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public Relationship validateUserForRelationshipRead(String          userId,
                                                        String          metadataCollectionName,
                                                        Relationship    instance) throws UserNotAuthorizedException,
                                                                                         InvalidParameterException,
                                                                                         PropertyServerException
    {
        return instance;
    }


    /**
     * Tests for whether a specific user should have the right to update an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipUpdate(String          userId,
                                                   String          metadataCollectionName,
                                                   Relationship    instance) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to delete an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipDelete(String       userId,
                                                   String       metadataCollectionName,
                                                   Relationship instance) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to restore an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param deletedRelationshipGUID String unique identifier (guid) for the relationship.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipRestore(String       userId,
                                                    String       metadataCollectionName,
                                                    String       deletedRelationshipGUID) throws UserNotAuthorizedException,
                                                                                                 InvalidParameterException,
                                                                                                 PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the guid on an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param newGUID the new guid for the instance.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipReIdentification(String       userId,
                                                             String       metadataCollectionName,
                                                             Relationship instance,
                                                             String       newGUID) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the type name of an instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param newTypeDefSummary details of this instance's new TypeDef.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipReTyping(String         userId,
                                                     String         metadataCollectionName,
                                                     Relationship   instance,
                                                     TypeDefSummary newTypeDefSummary) throws UserNotAuthorizedException,
                                                                                              InvalidParameterException,
                                                                                              PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to change the home of a instance within a repository.
     *
     * @param userId identifier of user
     * @param metadataCollectionName configurable name of the metadata collection
     * @param instance instance details
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository.
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public void  validateUserForRelationshipReHoming(String         userId,
                                                     String         metadataCollectionName,
                                                     Relationship   instance,
                                                     String         newHomeMetadataCollectionId,
                                                     String         newHomeMetadataCollectionName) throws UserNotAuthorizedException,
                                                                                                          InvalidParameterException,
                                                                                                          PropertyServerException
    {
    }


    /**
     * Tests for whether a reference copy should be saved to the repository.
     *
     * @param userId identifier of user
     * @param instance instance details
     * @return flag indicating whether the reference copy should be saved
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */

    @Override
    public boolean  validateEntityReferenceCopySave(String       userId,
                                                    EntityDetail instance) throws UserNotAuthorizedException,
                                                                                  InvalidParameterException,
                                                                                  PropertyServerException
    {
        return true;
    }


    /**
     * Tests for whether a reference copy should be saved to the repository.
     *
     * @param userId identifier of user
     * @param instance instance details
     * @return flag indicating whether the reference copy should be saved
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    @Override
    public boolean  validateRelationshipReferenceCopySave(String       userId,
                                                          Relationship instance) throws UserNotAuthorizedException,
                                                                                        InvalidParameterException,
                                                                                        PropertyServerException
    {
        return true;
    }
}
