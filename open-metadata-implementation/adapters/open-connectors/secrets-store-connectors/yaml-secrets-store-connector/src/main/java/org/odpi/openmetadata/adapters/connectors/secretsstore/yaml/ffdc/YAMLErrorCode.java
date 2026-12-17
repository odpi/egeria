/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.messagesets.ExceptionMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.ExceptionMessageSet;

/**
 * The YAMLErrorCode is used to define first failure data capture (FFDC) for errors that occur when working with
 * the Basic File Connector.  It is used in conjunction with both Checked and Runtime (unchecked) exceptions.
 * The 5 fields in the enum are:
 * <ul>
 *     <li>HTTP Error Code - for translating between REST and JAVA - Typically the numbers used are:</li>
 *     <li><ul>
 *         <li>500 - internal error</li>
 *         <li>400 - invalid parameters</li>
 *         <li>404 - not found</li>
 *         <li>409 - data conflict errors - eg item already defined</li>
 *     </ul></li>
 *     <li>Error Message Identifier - to uniquely identify the message</li>
 *     <li>Error Message Text - includes placeholder to allow additional values to be captured</li>
 *     <li>SystemAction - describes the result of the error</li>
 *     <li>UserAction - describes how a consumer should correct the error</li>
 * </ul>
 */
public enum YAMLErrorCode implements ExceptionMessageSet
{
    /**
     * YAML-SECRETS-STORE-CONNECTOR-400-001 - The {1} saved for user {0} would be read back as {2} rather than the requested {3}
     */
    UNACHIEVABLE_LIST_MEMBERSHIP(400, "YAML-SECRETS-STORE-CONNECTOR-400-001",
             "The {1} saved for user {0} would be read back as {2} rather than the requested {3}",
             "The user's account is not changed.  A user's security roles and groups are made up of the lists that name the user directly, plus the lists that contain those lists.  " +
                     "Saving an account can add or remove the user's direct memberships, but it cannot remove a membership the user gains through a nested list, " +
                     "and it cannot give a user a role through a list that is a security group (or a group through a list that is a security role).",
             "To remove an inherited role or group, remove the user from the list that it is inherited through, or change the nesting of the named lists in the user directory.  " +
                     "Check that each requested name is a named list of the right type.",
             "https://egeria-project.org/concepts/secrets-store-connector/"),

    /**
     * YAML-SECRETS-STORE-CONNECTOR-400-002 - User {0} cannot be removed from named list {1} because they are a member through the nested named list(s) {2}
     */
    INHERITED_LIST_MEMBERSHIP(400, "YAML-SECRETS-STORE-CONNECTOR-400-002",
             "User {0} cannot be removed from named list {1} because they are a member through the nested named list(s) {2}",
             "The user is a member of a named list that is itself a member of the requested list, so they would still be a member after the request.  Nothing has been changed.",
             "Remove the user from the nested list(s) named in the message, or remove the nested list from the requested list.",
             "https://egeria-project.org/concepts/secrets-store-connector/"),

    /**
     * YAML-SECRETS-STORE-CONNECTOR-500-002 - The connector received an unexpected IO exception when reading the file named {0}; the error message was: {1}
     */
    UNEXPECTED_IO_EXCEPTION(500, "YAML-SECRETS-STORE-CONNECTOR-500-002",
             "The connector received an unexpected IO exception when reading the file named {0}; the error message was: {1}",
             "The connector cannot save secrets to the file.",
             "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
             "https://egeria-project.org/concepts/secrets-store-connector/"),

    /**
     * YAML-SECRETS-STORE-CONNECTOR-500-003 - The connector received an unexpected {1} exception when writing the secrets file named {0}; the error message was: {2}
     */
    SECRETS_FILE_NOT_SAVED(500, "YAML-SECRETS-STORE-CONNECTOR-500-003",
             "The connector received an unexpected {1} exception when writing the secrets file named {0}; the error message was: {2}",
             "The change is not saved to the secrets file.  It is only held in memory until the connector next refreshes its secrets from the file, when it is lost.",
             "Use the details from the error message to determine why the file could not be written, then retry the request once it is resolved.",
             "https://egeria-project.org/concepts/secrets-store-connector/"),

    ;


    private final int    httpErrorCode;
    private final String errorMessageId;
    private final String errorMessage;
    private final String systemAction;
    private final String userAction;
    private final String url;


    /**
     * Constructor for the message definitions that have no page to link to.
     *
     * @param httpErrorCode   error code to use over REST calls
     * @param errorMessageId   unique id for the message
     * @param errorMessage   text for the message
     * @param systemAction   description of the action taken by the system when the error condition happened
     * @param userAction   instructions for resolving the error
     */
    YAMLErrorCode(int httpErrorCode, String errorMessageId, String errorMessage, String systemAction, String userAction)
    {
        this(httpErrorCode, errorMessageId, errorMessage, systemAction, userAction, null);
    }


    /**
     * The constructor expects to be passed one of the enumeration rows defined above.
     *
     * @param httpErrorCode   error code to use over REST calls
     * @param errorMessageId   unique id for the message
     * @param errorMessage   text for the message
     * @param systemAction   description of the action taken by the system when the error condition happened
     * @param userAction   instructions for resolving the error
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    YAMLErrorCode(int httpErrorCode, String errorMessageId, String errorMessage, String systemAction, String userAction, String url)
    {
        this.httpErrorCode = httpErrorCode;
        this.errorMessageId = errorMessageId;
        this.errorMessage = errorMessage;
        this.systemAction = systemAction;
        this.userAction = userAction;
        this.url        = url;
    }


    /**
     * Retrieve a message definition object for an exception.  This method is used when there are no message inserts.
     *
     * @return message definition object.
     */
    @Override
    public ExceptionMessageDefinition getMessageDefinition()
    {
        return new ExceptionMessageDefinition(httpErrorCode,
                                              errorMessageId,
                                              errorMessage,
                                              systemAction,
                                              userAction,
                                              url);
    }


    /**
     * Retrieve a message definition object for an exception.  This method is used when there are values to be inserted into the message.
     *
     * @param params array of parameters (all strings).  They are inserted into the message according to the numbering in the message text.
     * @return message definition object.
     */
    @Override
    public ExceptionMessageDefinition getMessageDefinition(String... params)
    {
        ExceptionMessageDefinition messageDefinition = new ExceptionMessageDefinition(httpErrorCode,
                                                                                      errorMessageId,
                                                                                      errorMessage,
                                                                                      systemAction,
                                                                                      userAction,
                                                                                      url);

        messageDefinition.setMessageParameters(params);

        return messageDefinition;
    }


    /**
     * JSON-style toString
     *
     * @return string of property names and values for this enum
     */
    @Override
    public String toString()
    {
        return "YAMLErrorCode{" +
                       "httpErrorCode=" + httpErrorCode +
                       ", errorMessageId='" + errorMessageId + '\'' +
                       ", errorMessage='" + errorMessage + '\'' +
                       ", systemAction='" + systemAction + '\'' +
                       ", userAction='" + userAction + '\'' +
                       ", url='" + url + '\'' +
                       '}';
    }
}
