/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.server;

import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ConnectorBroker;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountType;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.metadatasecurity.OpenMetadataPlatformSecurity;
import org.odpi.openmetadata.metadatasecurity.OpenMetadataUserSecurity;
import org.odpi.openmetadata.metadatasecurity.ffdc.OpenMetadataSecurityErrorCode;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataSecurityAccessControl;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataUserAccount;

import java.util.List;


/**
 * OpenMetadataPlatformSecurityVerifier provides the plug-in point for the open metadata platform connector
 */
public class OpenMetadataPlatformSecurityVerifier
{
    private static Connection                   platformSecurityConnection = null;
    private static OpenMetadataPlatformSecurity platformSecurityConnector = null;
    private static OpenMetadataUserSecurity     userSecurityConnector = null;


    /**
     * Override the default location of the configuration documents.
     *
     * @param userId calling user.
     * @param delegatingUserId external userId making request
     * @param serverPlatformURL URL Root of the server platform.
     * @param connection connection used to create and configure the connector that interacts with
     *                   the real store.
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized void setPlatformSecurityConnection(String       userId,
                                                                  String       delegatingUserId,
                                                                  String       serverPlatformURL,
                                                                  Connection   connection) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String methodName = "setPlatformSecurityConnection";

        /*
         * Validate that someone has authority to override the connector.
         */
        validatePlatformOperator(userId, delegatingUserId);

        try
        {
            ConnectorBroker connectorBroker = new ConnectorBroker();
            Connector       newConnector    = connectorBroker.getConnector(connection);

            platformSecurityConnector = (OpenMetadataPlatformSecurity)newConnector;

            if (newConnector instanceof OpenMetadataUserSecurity openMetadataUserSecurity)
            {
                userSecurityConnector     = openMetadataUserSecurity;
            }

            platformSecurityConnector.setPlatformName(serverPlatformURL);
            newConnector.start();
            platformSecurityConnection = connection;
        }
        catch (Exception error)
        {
            /*
             * The assumption is that any exceptions creating the new connector are down to a bad connection
             */
            throw new InvalidParameterException(OpenMetadataSecurityErrorCode.BAD_PLATFORM_SECURITY_CONNECTION.getMessageDefinition(error.getMessage(),
                                                                                                                                    connection.toString()),
                                                OpenMetadataPlatformSecurityVerifier.class.getName(),
                                                methodName,
                                                error,
                                                "connection");
        }
    }


    /**
     * Validates that the specified user and, if applicable, the delegating user are authorized to act as
     * platform operators for the OMAG server platform. If a platform security connector is configured,
     * it uses the connector to perform the validation.
     *
     * @param userId           the identifier of the calling user
     * @param delegatingUserId the identifier of an external user making a request on behalf of the calling user;
     *                         can be null if no delegation is involved
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    private static void validatePlatformOperator(String userId,
                                                 String delegatingUserId) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException
    {
        if (platformSecurityConnector != null)
        {
            platformSecurityConnector.validateUserAsOperatorForPlatform(userId);
            if (delegatingUserId != null)
            {
                platformSecurityConnector.validateUserAsOperatorForPlatform(delegatingUserId);
            }
        }
    }


    /**
     * Return the connection object for the configuration store.  Null is returned if the server should
     * use the default store.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @return connection response
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    public static synchronized Connection getPlatformSecurityConnection(String userId,
                                                                        String delegatingUserId) throws UserNotAuthorizedException,
                                                                                                        InvalidParameterException,
                                                                                                        PropertyServerException
    {
        /*
         * Validate that someone has authority to retrieve the connector.
         */
        validatePlatformOperator(userId, delegatingUserId);

        return platformSecurityConnection;
    }


    /**
     * Clear the connection object for the configuration store.  Null is returned if the server should
     * use the default store.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized void clearPlatformSecurityConnection(String userId,
                                                                    String delegatingUserId) throws UserNotAuthorizedException,
                                                                                                    InvalidParameterException,
                                                                                                    PropertyServerException
    {
        /*
         * Validate that someone has authority to override the connector.
         */
        validatePlatformOperator(userId, delegatingUserId);

        platformSecurityConnection = null;
        platformSecurityConnector  = null;
        userSecurityConnector      = null;
    }



    /**
     * Return the list of defined users.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param userAccountStatus status of the user - or null for any status
     * @param userAccountType   type of user - or null for any type
     * @return list of userIds
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized List<String> getUserList(String            userId,
                                                        String            delegatingUserId,
                                                        UserAccountStatus userAccountStatus,
                                                        UserAccountType   userAccountType) throws UserNotAuthorizedException,
                                                                                                  InvalidParameterException,
                                                                                                  PropertyServerException
    {
        if (userSecurityConnector != null)
        {
            /*
             * Validate that someone has authority to retrieve the user list.
             */
            validatePlatformOperator(userId, delegatingUserId);

            try
            {
                return userSecurityConnector.getUserList(userAccountStatus, userAccountType);
            }
            catch (Exception error)
            {
                return null;
            }
        }
        else
        {
            return null;
        }
    }


    /**
     * Return information about a user requesting a bearer token
     *
     * @param accountUserId           calling user
     * @return known details of the user, or null if the user is unknown
     * @throws InvalidParameterException  the user directory rejected the request.
     * @throws UserNotAuthorizedException the user directory refused the request for a reason other than an unknown user.
     * @throws PropertyServerException the user directory could not be read, so it is not known whether the user exists.
     */
    public static synchronized OpenMetadataUserAccount getLogonUser(String accountUserId) throws UserNotAuthorizedException,
                                                                                                 InvalidParameterException,
                                                                                                 PropertyServerException
    {
        final String methodName = "getLogonUser";

        if (userSecurityConnector != null)
        {
            return readUserAccount(accountUserId, methodName);
        }
        else
        {
            return null;
        }
    }


    /**
     * Return information about a user.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param accountUserId security access control identifier
     * @return known details of the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized OpenMetadataUserAccount getUserAccount(String userId,
                                                                      String delegatingUserId,
                                                                      String accountUserId) throws UserNotAuthorizedException,
                                                                                                   InvalidParameterException,
                                                                                                   PropertyServerException
    {
        final String methodName = "getUserAccount";

        if (userSecurityConnector != null)
        {
            /*
             * Validate that someone has authority to retrieve the user's account details.
             */
            if (accountUserId.equals(delegatingUserId))
            {
                /*
                 * The caller is retrieving their own account.
                 */
                validatePlatformOperator(userId, null);
            }
            else
            {
                validatePlatformOperator(userId, delegatingUserId);
            }

            OpenMetadataUserAccount userAccount = readUserAccount(accountUserId, methodName);

            if (userAccount != null)
            {
                /*
                 * Remove sensitive information from the user account before returning.
                 */
                userAccount.setSecrets(null);
            }

            return userAccount;
        }
        else
        {
            return null;
        }
    }


    /**
     * Read a user's account from the user security connector.  An unknown user is the only case that returns
     * null.  Any other problem - in particular a failure to read the user directory - is returned as an
     * exception, so it is never mistaken for an unknown user (which would, for example, make an administrator
     * look like an ordinary user).
     *
     * @param accountUserId user to retrieve
     * @param methodName calling method
     * @return user account, or null if the user is unknown
     * @throws InvalidParameterException  the user directory rejected the request.
     * @throws UserNotAuthorizedException the user directory refused the request for a reason other than an unknown user.
     * @throws PropertyServerException the user directory could not be read.
     */
    private static OpenMetadataUserAccount readUserAccount(String accountUserId,
                                                           String methodName) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException
    {
        try
        {
            return userSecurityConnector.getUserAccount(accountUserId);
        }
        catch (UserNotAuthorizedException error)
        {
            if (OpenMetadataSecurityErrorCode.UNKNOWN_USER.getMessageDefinition().getMessageId().equals(error.getReportedErrorMessageId()))
            {
                return null;
            }

            throw error;
        }
        catch (InvalidParameterException | PropertyServerException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            throw new PropertyServerException(OpenMetadataSecurityErrorCode.USER_DIRECTORY_UNAVAILABLE.getMessageDefinition(error.getClass().getName(),
                                                                                                                             "retrieve",
                                                                                                                             accountUserId,
                                                                                                                             error.getMessage()),
                                              OpenMetadataPlatformSecurityVerifier.class.getName(),
                                              methodName,
                                              error);
        }
    }


    /**
     * Update information about a specific user.  This is used to update user details and reset the password
     * during logon.
     *
     * @param userAccount security properties about the user
     * @throws InvalidParameterException  the user directory rejected the account.
     * @throws UserNotAuthorizedException the user directory refused the change.
     * @throws PropertyServerException the user directory could not be updated, so the change may not have been saved.
     */
    public static synchronized void updateLoginUserAccount(OpenMetadataUserAccount userAccount) throws UserNotAuthorizedException,
                                                                                                        InvalidParameterException,
                                                                                                        PropertyServerException
    {
        if ((userSecurityConnector != null) && (userAccount != null))
        {
            userSecurityConnector.setUserAccount(userAccount);
        }
    }

    /**
     * Update information about a specific user.  This is used to update user details and reset the password.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param userAccount security properties about the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized void updateUserAccount(String                  userId,
                                                      String                  delegatingUserId,
                                                      OpenMetadataUserAccount userAccount) throws UserNotAuthorizedException,
                                                                                                  InvalidParameterException,
                                                                                                  PropertyServerException
    {
        if ((userSecurityConnector != null) && (userAccount != null))
        {
            /*
             * Validate that someone has authority to update the user's account details.
             */
            validatePlatformOperator(userId, delegatingUserId);
            userSecurityConnector.setUserAccount(userAccount);
        }
    }


    /**
     * Delete information about a specific user.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param accountUserId      calling user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized void deleteUserAccount(String userId,
                                                      String delegatingUserId,
                                                      String accountUserId) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException
    {
        /*
         * Validate that someone has authority to delete the user's account details.
         */
        validatePlatformOperator(userId, delegatingUserId);

        if (userSecurityConnector != null)
        {
            userSecurityConnector.deleteUserAccount(accountUserId);
        }
    }


    /**
     * Add a user as a direct member of a security list (a security role or group), leaving the rest of their
     * account unchanged.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param accountUserId    user to add
     * @param securityListName name of the security list
     * @throws InvalidParameterException  the security list is not defined, or the request is not supported.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request, or the
     *                                    account user is not known.
     * @throws PropertyServerException the user directory could not be used.
     */
    public static synchronized void addUserToSecurityList(String userId,
                                                          String delegatingUserId,
                                                          String accountUserId,
                                                          String securityListName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException
    {
        /*
         * Validate that someone has authority to change the user's account details.
         */
        validatePlatformOperator(userId, delegatingUserId);

        if (userSecurityConnector != null)
        {
            userSecurityConnector.addUserToSecurityList(accountUserId, securityListName);
        }
    }


    /**
     * Remove a user's membership of a security list (a security role or group), leaving the rest of their
     * account unchanged.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param accountUserId    user to remove
     * @param securityListName name of the security list
     * @throws InvalidParameterException  the security list is not defined, the membership is inherited through a
     *                                    nested list, or the request is not supported.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException the user directory could not be used.
     */
    public static synchronized void removeUserFromSecurityList(String userId,
                                                               String delegatingUserId,
                                                               String accountUserId,
                                                               String securityListName) throws UserNotAuthorizedException,
                                                                                               InvalidParameterException,
                                                                                               PropertyServerException
    {
        /*
         * Validate that someone has authority to change the user's account details.
         */
        validatePlatformOperator(userId, delegatingUserId);

        if (userSecurityConnector != null)
        {
            userSecurityConnector.removeUserFromSecurityList(accountUserId, securityListName);
        }
    }


    /**
     * Return information about a security access control.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param controlName security access control identifier
     * @return known details of the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized OpenMetadataSecurityAccessControl getSecurityAccessControl(String userId,
                                                                                          String delegatingUserId,
                                                                                          String controlName) throws UserNotAuthorizedException,
                                                                                                                     InvalidParameterException,
                                                                                                                     PropertyServerException
    {
        if (userSecurityConnector != null)
        {
            /*
             * Validate that someone has authority to retrieve the security access control.
             */
            validatePlatformOperator(userId, delegatingUserId);

            try
            {
                return userSecurityConnector.getSecurityAccessControl(controlName);
            }
            catch (Exception error)
            {
                return null;
            }
        }
        else
        {
            return null;
        }
    }


    /**
     * Update information about a specific security access control.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param securityAccessControl security properties about the control
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized void setSecurityAccessControl(String                            userId,
                                                             String                            delegatingUserId,
                                                             OpenMetadataSecurityAccessControl securityAccessControl) throws UserNotAuthorizedException,
                                                                                                                             InvalidParameterException,
                                                                                                                             PropertyServerException
    {
        if ((userSecurityConnector != null) && (securityAccessControl != null))
        {
            /*
             * Validate that someone has authority to update the user's account details.
             */
            validatePlatformOperator(userId, delegatingUserId);
            userSecurityConnector.setSecurityAccessControl(securityAccessControl);
        }
    }


    /**
     * Delete information about a specific user.
     *
     * @param userId           calling user
     * @param delegatingUserId external userId making request
     * @param controlName      calling user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    public static synchronized void deleteSecurityAccessControl(String userId,
                                                                String delegatingUserId,
                                                                String controlName) throws UserNotAuthorizedException,
                                                                                           InvalidParameterException,
                                                                                           PropertyServerException
    {
        /*
         * Validate that someone has authority to delete the user's account details.
         */
        validatePlatformOperator(userId, delegatingUserId);

        if (userSecurityConnector != null)
        {
            userSecurityConnector.deleteSecurityAccessControl(controlName);
        }
    }


    /**
     * Check that the calling user is authorized to create new servers.
     *
     * @param userId calling user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    public static synchronized void validateUserForNewServer(String userId) throws UserNotAuthorizedException,
                                                                                   PropertyServerException,
                                                                                   InvalidParameterException
    {
        if (platformSecurityConnector != null)
        {
            platformSecurityConnector.validateUserForNewServer(userId);
        }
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
    public static synchronized void  validateUserAsOperatorForPlatform(String   userId) throws UserNotAuthorizedException,
                                                                                               InvalidParameterException,
                                                                                               PropertyServerException
    {
        if (platformSecurityConnector != null)
        {
            platformSecurityConnector.validateUserAsOperatorForPlatform(userId);
        }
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
    public static synchronized void  validateUserAsInvestigatorForPlatform(String   userId) throws UserNotAuthorizedException,
                                                                                                   InvalidParameterException,
                                                                                                   PropertyServerException
    {
        if (platformSecurityConnector != null)
        {
            platformSecurityConnector.validateUserAsInvestigatorForPlatform(userId);
        }
    }
}
