/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.connectors;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingComponent;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDescription;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStoreConfigurationProperty;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.OCFErrorCode;
import org.odpi.openmetadata.frameworks.connectors.properties.users.NamedList;
import org.odpi.openmetadata.frameworks.connectors.properties.users.SecretsCollection;
import org.odpi.openmetadata.frameworks.connectors.properties.users.SecurityAccessControl;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccount;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;

import java.util.Date;
import java.util.Map;

/**
 * SecretsStoreConnector is the interface for a connector that is able to retrieve secrets (passwords, certificates, ...) from a secure location.
 * The secrets store connector is embedded in a connector that needs one or more secrets to perform its tasks.  Both connectors are initialised
 * together by the ConnectorBroker.  The secrets store connector is called by the surrounding connector to extract the needed secrets.
 * When the ConnectorBroker detects that there is a secrets store connector embedded in another connector, it attempts to retrieve the standard
 * secrets for the corresponding connection object (if they are null):
 *
 * <ul>
 *     <li>userId</li>
 *     <li>clearPassword</li>
 *     <li>encryptedPassword</li>
 * </ul>
 *
 * This means that even if the outer connector is written to expect these secrets in its connection object, they do not need to be stored
 * in the connection object (ie in the configuration document or in the metadata store) but will be placed in the right fields by the
 * ConnectorBroker.
 * If the name(s) of the secret(s) needed by the connector must be configured, they can be stored in the secureProperties.
 */
public abstract class SecretsStoreConnector extends ConnectorBase implements AuditLoggingComponent
{
    protected String   secretsCollectionName = null;
    private   Date     secretsTimeout        = new Date();


    /**
     * Return the component description that is used by this connector in the audit log.
     *
     * @return id, name, description, wiki page URL.
     */
    @Override
    public ComponentDescription getConnectorComponentDescription()
    {
        if ((this.auditLog != null) && (this.auditLog.getReport() != null))
        {
            return auditLog.getReport().getReportingComponent();
        }

        return null;
    }


    /**
     * Receive an audit log object that can be used to record audit log messages.  The caller has initialized it
     * with the correct component description and log destinations.
     *
     * @param auditLog audit log object
     */
    @Override
    public void setAuditLog(AuditLog auditLog)
    {
        this.auditLog = auditLog;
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

        final String methodName = "start";

        secretsCollectionName = super.getStringConfigurationProperty(SecretsStoreConfigurationProperty.SECRETS_COLLECTION_NAME.getName(),
                                                                     connectionBean.getConfigurationProperties());

        if ((secretsCollectionName == null) && (isSecretsCollectionNameRequired()))
        {
            throwMissingConfigurationProperty(this.getClass().getName(),
                                              "secrets",
                                              SecretsStoreConfigurationProperty.SECRETS_COLLECTION_NAME.getName(),
                                              methodName);
        }

        checkSecretsStillValid();
    }


    /**
     * Does this connector need the secretsCollectionName configuration property to start?  A connector that
     * works with a single collection does, which is the default.  One that manages whole collections - and so
     * is told which collection to use on each request - overrides this to return false.
     *
     * @return boolean
     */
    protected boolean isSecretsCollectionNameRequired()
    {
        return true;
    }


    /**
     * Called by subclass to determine if the secrets should be refreshed
     */
    public void checkSecretsStillValid() throws ConnectorCheckedException
    {
        if ((secretsTimeout != null) && (! secretsTimeout.after(new Date())))
        {
            refreshSecrets();
            resetRefreshTime();
        }
    }


    /**
     * Return the name of the configured secrets collection name.
     *
     * @return string name
     */
    public String getSecretsCollectionName()
    {
        return secretsCollectionName;
    }


    /**
     * Return the location of the secrets store. (Endpoint network address.)
     *
     * @return string
     */
    public String getSecretsLocation()
    {
        return connectionBean.getEndpoint().getNetworkAddress();
    }


    /**
     * Return the class name of this connector's provider.
     *
     * @return string
     */
    public String getSecretsProvider()
    {
        return connectionBean.getConnectorType().getConnectorProviderClassName();
    }


    /**
     * Request that the subclass refreshes its secrets.
     */
    protected abstract void refreshSecrets() throws ConnectorCheckedException;


    /**
     * Request that the subclass saves its secrets.
     */
    protected abstract void saveSecrets() throws ConnectorCheckedException;


    /**
     * Reset the next refresh time
     *
     * @throws ConnectorCheckedException problem with the store
     */
    protected void resetRefreshTime() throws ConnectorCheckedException
    {
        long refreshTimeInterval = getRefreshTimeInterval();

        if (refreshTimeInterval != 0L)
        {
            long newRefreshTime = new Date().getTime() + (refreshTimeInterval * 60 * 1000);
            secretsTimeout = new Date(newRefreshTime);
        }
    }


    /**
     * Retrieve a secret from the secrets store.
     *
     * @param secretName name of the secret.
     * @return secret
     * @throws ConnectorCheckedException a problem with the connector
     */
    abstract public String getSecret(String secretName) throws ConnectorCheckedException;


    /**
     * Retrieve the refresh time from the secrets store.
     *
     * @return how long the secrets can be cached - 0 means indefinitely
     * @throws ConnectorCheckedException a problem with the connector
     */
    abstract public long   getRefreshTimeInterval() throws ConnectorCheckedException;


    /**
     * Return whether this connector can save and delete whole secrets collections - see saveSecretsCollection()
     * and deleteSecretsCollection().  Most secrets stores are read-only to Egeria, so the default is false.
     *
     * @return boolean
     */
    public boolean isSecretsCollectionUpdateSupported()
    {
        return false;
    }


    /**
     * Create or replace a secrets collection in the secrets store.  A connector that supports this overrides it,
     * along with isSecretsCollectionUpdateSupported().
     *
     * @param collectionName name of the collection
     * @param newSecretsCollection the collection's contents
     * @throws ConnectorCheckedException this connector does not support changes to its secrets collections,
     *                                   or there was a problem saving the collection
     */
    public void saveSecretsCollection(String            collectionName,
                                      SecretsCollection newSecretsCollection) throws ConnectorCheckedException
    {
        throw this.getSecretsCollectionUpdateNotSupported("saveSecretsCollection", collectionName);
    }


    /**
     * Remove a secrets collection from the secrets store.  A connector that supports this overrides it, along
     * with isSecretsCollectionUpdateSupported().
     *
     * @param collectionName name of the collection
     * @throws ConnectorCheckedException this connector does not support changes to its secrets collections,
     *                                   or there was a problem deleting the collection
     */
    public void deleteSecretsCollection(String collectionName) throws ConnectorCheckedException
    {
        throw this.getSecretsCollectionUpdateNotSupported("deleteSecretsCollection", collectionName);
    }


    /**
     * Build the exception for a secrets collection update this connector does not support.
     *
     * @param methodName operation requested
     * @param collectionName collection named on the request
     * @return exception to throw
     */
    private ConnectorCheckedException getSecretsCollectionUpdateNotSupported(String methodName,
                                                                             String collectionName)
    {
        return new ConnectorCheckedException(OCFErrorCode.SECRETS_COLLECTION_UPDATE_NOT_SUPPORTED.getMessageDefinition(this.getClass().getName(),
                                                                                                                      methodName,
                                                                                                                      collectionName),
                                             this.getClass().getName(),
                                             methodName);
    }


    /**
     * Retrieve the requested user definitions stored in the secrets collection.
     *
     * @param userId userId for the lookup
     * @return associated user details or null
     * @throws ConnectorCheckedException a problem with the connector
     */
    public UserAccount getUser(String userId) throws ConnectorCheckedException
    {
        return null;
    }


    /**
     * Save the requested user definitions in the secrets collection.
     *
     * @param userId      userId for the lookup
     * @param userAccount associated user details
     * @throws ConnectorCheckedException a problem with the connector
     */
    public void saveUser(String      userId,
                         UserAccount userAccount) throws ConnectorCheckedException
    {
    }


    /**
     * Delete the requested user definitions stored in the secrets collection.
     *
     * @param userId userId for the lookup
     * @throws ConnectorCheckedException a problem with the connector
     */
    public void deleteUser(String userId) throws ConnectorCheckedException
    {
    }


    /**
     * Add a user as a direct member of a named list (a security role or group), leaving the rest of their
     * account unchanged.  Nothing changes if the user is already a direct member.
     *
     * @param userId user to add
     * @param listName name of a named list defined in the secrets collection
     * @throws ConnectorCheckedException the named list is not defined (OCF-CONNECTOR-400-015), this connector
     *                                   cannot change named lists (OCF-CONNECTOR-400-014), or there was a
     *                                   problem with the secrets store
     */
    public void addUserToNamedList(String userId,
                                   String listName) throws ConnectorCheckedException
    {
        throw this.getNamedListUpdateNotSupported("addUserToNamedList", userId, listName);
    }


    /**
     * Remove a user's membership of a named list (a security role or group), leaving the rest of their
     * account unchanged.  Nothing changes if the user is not a member.  A membership that the user only has
     * because the list contains another list they belong to cannot be removed this way.
     *
     * @param userId user to remove
     * @param listName name of a named list defined in the secrets collection
     * @throws ConnectorCheckedException the named list is not defined (OCF-CONNECTOR-400-015), the user's
     *                                   membership is inherited through a nested list (HTTP code 400), this
     *                                   connector cannot change named lists (OCF-CONNECTOR-400-014), or there
     *                                   was a problem with the secrets store
     */
    public void removeUserFromNamedList(String userId,
                                        String listName) throws ConnectorCheckedException
    {
        throw this.getNamedListUpdateNotSupported("removeUserFromNamedList", userId, listName);
    }


    /**
     * Build the exception for a named list update this connector does not support.
     *
     * @param methodName operation requested
     * @param userId user named on the request
     * @param listName named list named on the request
     * @return exception to throw
     */
    private ConnectorCheckedException getNamedListUpdateNotSupported(String methodName,
                                                                     String userId,
                                                                     String listName)
    {
        return new ConnectorCheckedException(OCFErrorCode.NAMED_LIST_UPDATE_NOT_SUPPORTED.getMessageDefinition(this.getClass().getName(),
                                                                                                             methodName,
                                                                                                             userId,
                                                                                                             listName),
                                             this.getClass().getName(),
                                             methodName);
    }


    /**
     * Retrieve any user definitions stored in the secrets collection.
     *
     * @return map of userIds to user details
     * @throws ConnectorCheckedException a problem with the connector
     */
    public Map<String, UserAccount> getUsers() throws ConnectorCheckedException
    {
        return null;
    }


    /**
     * Save the requested security access control in the secrets collection.
     *
     * @param controlName      controlName for the lookup
     * @param securityAccessControl associated control details
     * @throws ConnectorCheckedException a problem with the connector
     */
    public void saveSecurityAccessControl(String                controlName,
                                          SecurityAccessControl securityAccessControl) throws ConnectorCheckedException
    {
    }



    /**
     * Delete the requested security access control stored in the secrets collection.
     *
     * @param controlName control for the lookup
     * @throws ConnectorCheckedException a problem with the connector
     */
    public void deleteSecurityAccessControl(String controlName) throws ConnectorCheckedException
    {
    }


    /**
     * Look up a particular named list in the collection.
     *
     * @param listName name of a list
     * @return corresponding named list or null
     * @throws ConnectorCheckedException a problem with the connector
     */
    public NamedList getNamedList(String listName) throws  ConnectorCheckedException
    {
        return null;
    }


    /**
     * Return all the known named lists in this collection
     *
     * @return map of named lists in this collection
     * @throws ConnectorCheckedException a problem with the connector
     */
    public Map<String, NamedList> getNamedLists() throws ConnectorCheckedException
    {
        return null;
    }


    /**
     * Look up a particular named security access control in the collection.
     *
     * @param controlName name of the control
     * @return corresponding named control or null
     * @throws ConnectorCheckedException a problem with the connector
     */
    public SecurityAccessControl getSecurityAccessControl(String controlName) throws ConnectorCheckedException
    {
        return null;
    }


    /**
     * Return all the security access controls in the collection, with their named lists resolved.  A security
     * connector uses this to work out in advance which governance zones a user may access, so that a query can
     * be limited to the elements in those zones.  A secrets store that cannot list its controls returns null,
     * and the caller must then look up each control by name.
     *
     * @return map of control name to control, or null if the controls cannot be listed
     * @throws ConnectorCheckedException a problem with the connector
     */
    public Map<String, SecurityAccessControl> getSecurityAccessControls() throws ConnectorCheckedException
    {
        return null;
    }
}
