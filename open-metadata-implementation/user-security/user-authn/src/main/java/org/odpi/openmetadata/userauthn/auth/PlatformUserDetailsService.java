/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.userauthn.auth;

import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataUserAccount;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataPlatformSecurityVerifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * PlatformUserDetails details service for the platform user repository.  This is called during the logon process.
 * It retrieves details of the user's account from the user directory.
 */
@Service("userService")
@ConditionalOnProperty(value = "authentication.source", havingValue = "platform")
public class PlatformUserDetailsService implements UserDetailsService
{
    /**
     * Used to validate the user account is active.
     */
    private final AccountStatusUserDetailsChecker detailsChecker = new AccountStatusUserDetailsChecker();

    /**
     * Retrieve the user account from the secrets store.  This is called when a user requests a token.
     *
     * @param userId calling user
     * @return user details to check
     * @throws UsernameNotFoundException unrecognized user id
     * @throws InternalAuthenticationServiceException the user directory could not be read, so it is not known
     *                                                whether the user exists
     */
    @Override
    public final PlatformUserDetails loadUserByUsername(String userId) throws UsernameNotFoundException
    {
        OpenMetadataUserAccount userAccount;

        try
        {
            userAccount = OpenMetadataPlatformSecurityVerifier.getLogonUser(userId);
        }
        catch (Exception error)
        {
            /*
             * This is not an unknown user: the user directory could not be read.
             */
            throw new InternalAuthenticationServiceException("Unable to read the user directory for user " + userId + ": " + error.getMessage(), error);
        }

        if (userAccount != null)
        {
            PlatformUserDetails user = new PlatformUserDetails(userAccount);

            detailsChecker.check(user);

            return user;
        }
        else
        {
            throw new UsernameNotFoundException("No user called: " + userId);
        }
    }
}



