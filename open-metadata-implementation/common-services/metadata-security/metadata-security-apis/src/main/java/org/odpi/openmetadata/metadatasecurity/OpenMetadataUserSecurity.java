/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.metadatasecurity;

import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountType;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.metadatasecurity.ffdc.OpenMetadataSecurityErrorCode;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataSecurityAccessControl;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataUserAccount;

import java.util.List;

/**
 * This interface is used to authenticate a user and return the properties known about them that can be included in
 * the resulting JWT token.
 */
public interface OpenMetadataUserSecurity
{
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
    List<String> getUserList(UserAccountStatus userAccountStatus,
                             UserAccountType   userAccountType) throws UserNotAuthorizedException,
                                                                       InvalidParameterException,
                                                                       PropertyServerException;

    /**
     * Retrieve information about a specific user
     *
     * @param userId calling user
     * @return security properties about the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
   OpenMetadataUserAccount getUserAccount(String userId) throws UserNotAuthorizedException,
                                                                InvalidParameterException,
                                                                PropertyServerException;


    /**
     * Create/update information about a specific user.  This is used to update user details and reset the password.
     *
     * @param userAccount security properties about the user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    void setUserAccount(OpenMetadataUserAccount userAccount) throws UserNotAuthorizedException,
                                                                    InvalidParameterException,
                                                                    PropertyServerException;


    /**
     * Delete information about a specific user.
     *
     * @param userId      calling user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    void deleteUserAccount(String userId) throws UserNotAuthorizedException,
                                                 InvalidParameterException,
                                                 PropertyServerException;


    /**
     * Add a user as a direct member of a security list (a security role or group), leaving the rest of their
     * account unchanged.  Nothing changes if the user is already a direct member.
     *
     * @param userId user to add
     * @param securityListName name of a security list that is already defined
     * @throws InvalidParameterException  the security list is not defined, or this connector does not support the request.
     * @throws UserNotAuthorizedException the user is not known.
     * @throws PropertyServerException the user directory could not be used.
     */
    default void addUserToSecurityList(String userId,
                                       String securityListName) throws UserNotAuthorizedException,
                                                                       InvalidParameterException,
                                                                       PropertyServerException
    {
        throw getSecurityListUpdateNotSupported("addUserToSecurityList", userId, securityListName);
    }


    /**
     * Remove a user's membership of a security list (a security role or group), leaving the rest of their
     * account unchanged.  Nothing changes if the user is not a member.  A membership the user only has because
     * the list contains another list they belong to cannot be removed this way.
     *
     * @param userId user to remove
     * @param securityListName name of a security list
     * @throws InvalidParameterException  the security list is not defined, the membership is inherited through a
     *                                    nested list, or this connector does not support the request.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException the user directory could not be used.
     */
    default void removeUserFromSecurityList(String userId,
                                            String securityListName) throws UserNotAuthorizedException,
                                                                            InvalidParameterException,
                                                                            PropertyServerException
    {
        throw getSecurityListUpdateNotSupported("removeUserFromSecurityList", userId, securityListName);
    }


    /**
     * Build the exception for a connector that does not support changes to security list membership.
     *
     * @param methodName operation requested
     * @param userId user named on the request
     * @param securityListName list named on the request
     * @return exception to throw
     */
    private InvalidParameterException getSecurityListUpdateNotSupported(String methodName,
                                                                        String userId,
                                                                        String securityListName)
    {
        return new InvalidParameterException(OpenMetadataSecurityErrorCode.SECURITY_LIST_UPDATE_NOT_SUPPORTED.getMessageDefinition(this.getClass().getName(),
                                                                                                                                 methodName,
                                                                                                                                 userId,
                                                                                                                                 securityListName),
                                             this.getClass().getName(),
                                             methodName,
                                             "securityListName");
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
    OpenMetadataSecurityAccessControl getSecurityAccessControl(String controlName) throws UserNotAuthorizedException,
                                                                                          InvalidParameterException,
                                                                                          PropertyServerException;


    /**
     * Create/update information about a specific security access control.
     *
     * @param securityAccessControl control properties
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    void setSecurityAccessControl(OpenMetadataSecurityAccessControl securityAccessControl) throws UserNotAuthorizedException,
                                                                                                  InvalidParameterException,
                                                                                                  PropertyServerException;


    /**
     * Delete information about a specific security access control.
     *
     * @param securityAccessControl calling user
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException    unable to retrieve necessary information to make the decision.
     */
    void deleteSecurityAccessControl(String securityAccessControl) throws UserNotAuthorizedException,
                                                                          InvalidParameterException,
                                                                          PropertyServerException;


    /**
     * Determine the appropriate setting for the default zones depending on the user and the
     * default zones set up for the service.  This is called whenever an element is created.
     *
     * @param initialZones default setting of the default zones from the caller's create request.
     * @param typeName type of the element
     * @param serviceName name of the called service
     * @param userId name of the user
     *
     * @return list of default zones for the user
     * @throws InvalidParameterException one of the parameter values is invalid
     * @throws PropertyServerException a problem calculating the zones
     * @throws UserNotAuthorizedException unknown user
     */
    List<String> getDefaultZonesForUser(List<String>  initialZones,
                                        String        typeName,
                                        String        serviceName,
                                        String        userId) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException;


    /**
     * Return the governance zones to set on an element that the user is publishing.  This is called whenever
     * an element is published, and the element's zones are replaced by the list returned.  A null or empty
     * list means that the element is to have no zones, which makes it visible to all users.
     * <br><br>
     * An implementation that does not manage publish zones returns the current zones, so that the element is
     * unchanged.  One that does, and finds no publish zones defined for the user, throws
     * UserNotAuthorizedException rather than guess whether the element should be left alone or opened up.
     *
     * @param currentZones the zones that the element is in now
     * @param typeName type of the element
     * @param serviceName name of the called service
     * @param userId name of the user
     *
     * @return list of published zones for the user - null or empty to remove all zones
     * @throws InvalidParameterException one of the parameter values is invalid
     * @throws PropertyServerException a problem calculating the zones
     * @throws UserNotAuthorizedException unknown user, or no publish zones are defined for the user
     */
    List<String> getPublishZonesForUser(List<String>  currentZones,
                                        String        typeName,
                                        String        serviceName,
                                        String        userId) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException;


    /**
     * Return the governance zones to set on an element that the user is withdrawing.  This is called whenever
     * an element is withdrawn, and the element's zones are replaced by the list returned.  A null or empty
     * list means that the element is to have no zones, which makes it visible to all users.
     * <br><br>
     * An implementation that does not manage default zones returns the current zones, so that the element is
     * unchanged.  One that does, and finds no default zones defined for the user, throws
     * UserNotAuthorizedException rather than guess whether the element should be left alone or opened up.
     *
     * @param currentZones the zones that the element is in now
     * @param typeName type of the element
     * @param serviceName name of the called service
     * @param userId name of the user
     *
     * @return list of zones for a withdrawn element - null or empty to remove all zones
     * @throws InvalidParameterException one of the parameter values is invalid
     * @throws PropertyServerException a problem calculating the zones
     * @throws UserNotAuthorizedException unknown user, or no default zones are defined for the user
     */
    List<String> getWithdrawZonesForUser(List<String>  currentZones,
                                         String        typeName,
                                         String        serviceName,
                                         String        userId) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException;
}
