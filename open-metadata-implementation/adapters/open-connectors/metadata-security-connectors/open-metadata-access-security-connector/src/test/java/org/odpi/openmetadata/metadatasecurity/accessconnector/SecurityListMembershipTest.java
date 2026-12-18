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
import org.testng.annotations.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.expectThrows;

/**
 * Adding or removing one user in one security list goes to every secrets store that defines the list.
 * A store that does not define it is skipped; a store that rejects the request is a bad request; a store that
 * cannot be used is an unavailable user directory.
 */
public class SecurityListMembershipTest
{
    private static final String USER = "garygeeke";
    private static final String LIST = "curators";

    private static final ConnectorCheckedException UNKNOWN_LIST =
            new ConnectorCheckedException(OCFErrorCode.UNKNOWN_NAMED_LIST.getMessageDefinition(LIST, "c", "s", "m", USER),
                                          SecurityListMembershipTest.class.getName(),
                                          "test");

    private static final ConnectorCheckedException REJECTED =
            new ConnectorCheckedException(OCFErrorCode.NAMED_LIST_UPDATE_NOT_SUPPORTED.getMessageDefinition("s", "m", USER, LIST),
                                          SecurityListMembershipTest.class.getName(),
                                          "test");

    private static final ConnectorCheckedException UNAVAILABLE =
            new ConnectorCheckedException(OCFErrorCode.CAUGHT_EXCEPTION.getMessageDefinition(),
                                          SecurityListMembershipTest.class.getName(),
                                          "test");


    @Test
    public void testAddGoesToTheStoreThatDefinesTheList() throws Exception
    {
        SecretsStoreConnector otherStore = this.storeWithUser();
        SecretsStoreConnector listStore  = this.storeWithUser();

        doThrow(UNKNOWN_LIST).when(otherStore).addUserToNamedList(USER, LIST);

        this.getConnector(otherStore, listStore).addUserToSecurityList(USER, LIST);

        verify(listStore).addUserToNamedList(USER, LIST);
    }


    @Test
    public void testAddForUnknownUserIsRejectedBeforeAnyChange() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        UserNotAuthorizedException error = expectThrows(UserNotAuthorizedException.class,
                                                        () -> this.getConnector(store).addUserToSecurityList(USER, LIST));

        assertEquals(error.getReportedErrorMessageId(), OpenMetadataSecurityErrorCode.UNKNOWN_USER.getMessageDefinition().getMessageId());
        verify(store, never()).addUserToNamedList(USER, LIST);
    }


    @Test
    public void testUndefinedListIsAnInvalidParameter() throws Exception
    {
        SecretsStoreConnector store = this.storeWithUser();

        doThrow(UNKNOWN_LIST).when(store).addUserToNamedList(USER, LIST);

        InvalidParameterException error = expectThrows(InvalidParameterException.class,
                                                       () -> this.getConnector(store).addUserToSecurityList(USER, LIST));

        assertEquals(error.getReportedErrorMessageId(), OCFErrorCode.UNKNOWN_NAMED_LIST.getMessageDefinition().getMessageId());
    }


    @Test
    public void testRejectedRemoveIsAnInvalidParameter() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        doThrow(REJECTED).when(store).removeUserFromNamedList(USER, LIST);

        expectThrows(InvalidParameterException.class, () -> this.getConnector(store).removeUserFromSecurityList(USER, LIST));
    }


    @Test
    public void testUnavailableStoreIsAPropertyServerException() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        doThrow(UNAVAILABLE).when(store).removeUserFromNamedList(USER, LIST);

        PropertyServerException error = expectThrows(PropertyServerException.class,
                                                     () -> this.getConnector(store).removeUserFromSecurityList(USER, LIST));

        assertEquals(error.getReportedErrorMessageId(), OpenMetadataSecurityErrorCode.USER_DIRECTORY_UNAVAILABLE.getMessageDefinition().getMessageId());
    }


    @Test
    public void testRemoveDoesNotNeedAnAccount() throws Exception
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        this.getConnector(store).removeUserFromSecurityList(USER, LIST);

        verify(store).removeUserFromNamedList(USER, LIST);
    }


    private SecretsStoreConnector storeWithUser() throws ConnectorCheckedException
    {
        SecretsStoreConnector store = mock(SecretsStoreConnector.class);

        when(store.getUser(USER)).thenReturn(new UserAccount());

        return store;
    }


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
