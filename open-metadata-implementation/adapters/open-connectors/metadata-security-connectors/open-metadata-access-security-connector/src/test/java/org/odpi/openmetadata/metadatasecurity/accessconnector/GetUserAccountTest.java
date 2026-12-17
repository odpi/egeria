/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccount;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountType;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.metadatasecurity.ffdc.OpenMetadataSecurityErrorCode;
import org.testng.annotations.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.expectThrows;

/**
 * A secrets store returns null for a user it does not know, and throws an exception when it cannot be read.
 * getUserAccount must keep these apart: an unknown user is reported as unknown, but a store that cannot be read
 * is reported as an error, because the user may well exist (and may be an administrator).
 */
public class GetUserAccountTest
{
    private static final String USER = "garygeeke";


    /**
     * A user held by a store is returned.
     */
    @Test
    public void testKnownUserIsReturned() throws Exception
    {
        assertEquals(this.getConnector(this.storeWithUser()).getUserAccount(USER).getUserId(), USER);
    }


    /**
     * No store holds the user and every store was read: the user is unknown.
     */
    @Test
    public void testUnknownUserIsReportedAsUnknown() throws Exception
    {
        UserNotAuthorizedException error = expectThrows(UserNotAuthorizedException.class,
                                                        () -> this.getConnector(this.emptyStore()).getUserAccount(USER));

        assertEquals(error.getReportedErrorMessageId(),
                     OpenMetadataSecurityErrorCode.UNKNOWN_USER.getMessageDefinition().getMessageId());
    }


    /**
     * The store cannot be read: this is an error, not an unknown user.
     */
    @Test
    public void testUnreadableStoreIsAnError() throws Exception
    {
        PropertyServerException error = expectThrows(PropertyServerException.class,
                                                     () -> this.getConnector(this.unreadableStore()).getUserAccount(USER));

        assertEquals(error.getReportedErrorMessageId(),
                     OpenMetadataSecurityErrorCode.USER_DIRECTORY_UNAVAILABLE.getMessageDefinition().getMessageId());
    }


    /**
     * One store cannot be read but a later one holds the user: the user is returned.
     */
    @Test
    public void testUserFoundInLaterStoreDespiteEarlierFailure() throws Exception
    {
        assertEquals(this.getConnector(this.unreadableStore(), this.storeWithUser()).getUserAccount(USER).getUserId(), USER);
    }


    /**
     * One store does not have the user and another cannot be read: it is not known whether the user exists,
     * so this is an error rather than an unknown user.
     */
    @Test
    public void testMissingInOneStoreAndUnreadableInAnotherIsAnError()
    {
        expectThrows(PropertyServerException.class,
                     () -> this.getConnector(this.emptyStore(), this.unreadableStore()).getUserAccount(USER));
    }


    private SecretsStoreConnector storeWithUser() throws ConnectorCheckedException
    {
        UserAccount userAccount = new UserAccount();

        userAccount.setUserAccountType(UserAccountType.EMPLOYEE);
        userAccount.setUserAccountStatus(UserAccountStatus.AVAILABLE);

        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenReturn(userAccount);

        return store;
    }


    private SecretsStoreConnector emptyStore() throws ConnectorCheckedException
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenReturn(null);

        return store;
    }


    private SecretsStoreConnector unreadableStore() throws ConnectorCheckedException
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenThrow(new ConnectorCheckedException(OpenMetadataSecurityErrorCode.UNKNOWN_USER.getMessageDefinition(USER),
                                                                          GetUserAccountTest.class.getName(),
                                                                          "getUser"));

        return store;
    }


    /**
     * A connector reading the supplied secrets stores, in order.
     */
    private OpenMetadataAccessSecurityConnector getConnector(SecretsStoreConnector... stores)
    {
        Map<String, SecretsStoreConnector> storeMap = new LinkedHashMap<>();

        for (int i = 0; i < stores.length; i++)
        {
            storeMap.put("store" + i, stores[i]);
        }

        OpenMetadataAccessSecurityConnector connector = new OpenMetadataAccessSecurityConnector()
        {
            {
                secretsStoreConnectorMap = storeMap;
            }
        };

        connector.setAuditLog(mock(AuditLog.class));

        return connector;
    }
}
