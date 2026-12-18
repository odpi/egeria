/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.OCFErrorCode;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccount;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.metadatasecurity.ffdc.OpenMetadataSecurityErrorCode;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataUserAccount;
import org.testng.annotations.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.expectThrows;

/**
 * Saving and deleting a user's account must report a secrets store that cannot be used as an error, not as an
 * unknown user: the account may not have been saved, or may still exist.  The other stores are still processed.
 */
public class ChangeUserAccountTest
{
    private static final String USER = "garygeeke";

    private static final ConnectorCheckedException STORE_FAILURE =
            new ConnectorCheckedException(OCFErrorCode.CAUGHT_EXCEPTION.getMessageDefinition(),
                                          ChangeUserAccountTest.class.getName(),
                                          "test");


    @Test
    public void testSaveSucceeds() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        this.getConnector(store).setUserAccount(this.account());

        verify(store).saveUser(eq(USER), any(UserAccount.class));
    }


    @Test
    public void testSaveFailureIsAnErrorAndOtherStoresAreStillUpdated() throws Exception
    {
        SecretsStoreConnector failingStore = mock(SecretsStoreConnector.class);
        SecretsStoreConnector goodStore    = mock(SecretsStoreConnector.class);

        doThrow(STORE_FAILURE).when(failingStore).saveUser(eq(USER), any(UserAccount.class));

        PropertyServerException error = expectThrows(PropertyServerException.class,
                                                     () -> this.getConnector(failingStore, goodStore).setUserAccount(this.account()));

        assertEquals(error.getReportedErrorMessageId(),
                     OpenMetadataSecurityErrorCode.USER_DIRECTORY_UNAVAILABLE.getMessageDefinition().getMessageId());
        verify(goodStore).saveUser(eq(USER), any(UserAccount.class));
    }


    /**
     * A store that rejects the account (HTTP 400) has not changed anything: this is a bad request, not an
     * unavailable user directory.
     */
    @Test
    public void testRejectedSaveIsAnInvalidParameter() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        doThrow(new ConnectorCheckedException(OCFErrorCode.SECRETS_COLLECTION_UPDATE_NOT_SUPPORTED.getMessageDefinition("s", "saveUser", "c"),
                                              ChangeUserAccountTest.class.getName(),
                                              "test"))
                .when(store).saveUser(eq(USER), any(UserAccount.class));

        expectThrows(InvalidParameterException.class, () -> this.getConnector(store).setUserAccount(this.account()));
    }


    @Test
    public void testDeleteSucceeds() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenReturn(new UserAccount());

        this.getConnector(store).deleteUserAccount(USER);

        verify(store).deleteUser(USER);
    }


    @Test
    public void testDeleteOfUnknownUserIsReportedAsUnknown() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenReturn(null);

        UserNotAuthorizedException error = expectThrows(UserNotAuthorizedException.class,
                                                        () -> this.getConnector(store).deleteUserAccount(USER));

        assertEquals(error.getReportedErrorMessageId(),
                     OpenMetadataSecurityErrorCode.UNKNOWN_USER.getMessageDefinition().getMessageId());
    }


    @Test
    public void testDeleteWhenStoreCannotBeReadIsAnError() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenThrow(STORE_FAILURE);

        PropertyServerException error = expectThrows(PropertyServerException.class,
                                                     () -> this.getConnector(store).deleteUserAccount(USER));

        assertEquals(error.getReportedErrorMessageId(),
                     OpenMetadataSecurityErrorCode.USER_DIRECTORY_UNAVAILABLE.getMessageDefinition().getMessageId());
    }


    @Test
    public void testDeleteFailureIsAnErrorEvenIfAnotherStoreDeletedTheUser() throws Exception
    {
        SecretsStoreConnector goodStore    = mock(SecretsStoreConnector.class);
        SecretsStoreConnector failingStore = mock(SecretsStoreConnector.class);

        when(goodStore.getUser(USER)).thenReturn(new UserAccount());
        when(failingStore.getUser(USER)).thenReturn(new UserAccount());
        doThrow(STORE_FAILURE).when(failingStore).deleteUser(USER);

        expectThrows(PropertyServerException.class,
                     () -> this.getConnector(goodStore, failingStore).deleteUserAccount(USER));

        verify(goodStore).deleteUser(USER);
    }


    private OpenMetadataUserAccount account()
    {
        OpenMetadataUserAccount userAccount = new OpenMetadataUserAccount();

        userAccount.setUserId(USER);

        return userAccount;
    }


    /**
     * A connector using the supplied secrets stores, in order.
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
