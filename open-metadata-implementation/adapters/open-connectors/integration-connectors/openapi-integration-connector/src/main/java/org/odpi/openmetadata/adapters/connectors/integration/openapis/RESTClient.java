/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openapis;


import org.odpi.openmetadata.adapters.connectors.integration.openapis.ffdc.OpenAPIIntegrationConnectorAuditCode;
import org.odpi.openmetadata.adapters.connectors.integration.openapis.ffdc.OpenAPIIntegrationConnectorErrorCode;
import org.odpi.openmetadata.adapters.connectors.restclients.RESTClientConnector;
import org.odpi.openmetadata.adapters.connectors.restclients.factory.RESTClientFactory;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingBase;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStorePurpose;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;

import java.util.Map;


/**
 * RESTClient is responsible for issuing calls to the OMAS REST APIs.
 */
public class RESTClient extends AuditLoggingBase
{
    protected String   serverName;             /* Initialized in constructor */
    protected String   url;                    /* Initialized in constructor */

    
    private final RESTClientConnector clientConnector;    /* Initialized in constructor */


    /**
     * Constructor for no authentication with audit log.
     *
     * @param serverName name of the OMAG Server to call
     * @param url URL root of the server platform where the OMAG Server is running.
     * @param secretsStoreProvider secrets store connector
     * @param secretsStoreLocation secrets store location
     * @param secretsStoreCollection secrets store collection
     * @param secretsStorePurpose the purpose to select
     * @param auditLog destination for log messages.
     *
     * @throws InvalidParameterException a problem creating the client-side components to issue any
     * REST API calls.
     */
    protected RESTClient(String              serverName,
                         String              url,
                         String              secretsStoreProvider,
                         String              secretsStoreLocation,
                         String              secretsStoreCollection,
                         SecretsStorePurpose secretsStorePurpose,
                         AuditLog            auditLog) throws InvalidParameterException
    {
        super(auditLog);

        final String  methodName = "RESTClient(no authentication)";

        this.serverName = serverName;
        this.url = url;

        try
        {
            RESTClientFactory factory = new RESTClientFactory(serverName,
                                                              url,
                                                              secretsStoreProvider,
                                                              secretsStoreLocation,
                                                              secretsStoreCollection,
                                                              secretsStorePurpose.getName(),
                                                              auditLog);

            this.clientConnector = factory.getClientConnector();
        }
        catch (Exception error)
        {
            throw new InvalidParameterException(OpenAPIIntegrationConnectorErrorCode.NULL_URL.getMessageDefinition(serverName, error.getMessage()),
                                                this.getClass().getName(),
                                                methodName,
                                                error,
                                                "url or serverName");
        }
    }


    /**
     * Constructor for simple userId and password authentication with audit log.
     *
     * @param serverName name of the OMAG Server to call
     * @param url URL root of the server platform where the OMAG Server is running.
     * @param secretsStoreConnectorMap connectors to secrets stores
     * @param auditLog destination for log messages.
     * @throws InvalidParameterException a problem creating the client-side components to issue any
     * REST API calls.
     */
    protected RESTClient(String                             serverName,
                         String                             url,
                         Map<String, SecretsStoreConnector> secretsStoreConnectorMap,
                         AuditLog                           auditLog) throws InvalidParameterException
    {
        super(auditLog);

        final String  methodName = "RESTClient(userId and password)";

        this.serverName = serverName;
        this.url = url;

        try
        {
            RESTClientFactory  factory = new RESTClientFactory(serverName,
                                                               url,
                                                               secretsStoreConnectorMap,
                                                               auditLog);

            this.clientConnector = factory.getClientConnector();
        }
        catch (Exception  error)
        {
            throw new InvalidParameterException(OpenAPIIntegrationConnectorErrorCode.NULL_URL.getMessageDefinition(serverName, error.getMessage()),
                                                this.getClass().getName(),
                                                methodName,
                                                error,
                                                "url or serverName");
        }
    }


    /**
     * Issue a GET REST call that returns a response object.
     *
     * @param <T> return type
     * @param methodName  name of the method being called.
     * @param returnClass class of the response object.
     * @param urlTemplate template of the URL for the REST API call with place-holders for the parameters.
     *
     * @return response object
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected <T> T callGetRESTCallNoParams(String    methodName,
                                            Class<T>  returnClass,
                                            String    urlTemplate) throws PropertyServerException
    {
        try
        {
            return clientConnector.callGetRESTCall(methodName, returnClass, urlTemplate);
        }
        catch (Exception error)
        {
            logRESTCallException(methodName, error);
        }

        return null;
    }


    /**
     * Issue a GET REST call for a resource that may not exist.
     *
     * @param methodName  name of the method being called.
     * @param resourceURL URL of the resource
     *
     * @return the content of the resource, or null if the server replied that there is nothing at this URL
     * (HTTP status 404)
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected String getOptionalResource(String methodName,
                                         String resourceURL) throws PropertyServerException
    {
        try
        {
            return clientConnector.callGetRESTCall(methodName, String.class, resourceURL);
        }
        catch (Exception error)
        {
            if (isNotFound(error))
            {
                return null;
            }

            logRESTCallException(methodName, error);
        }

        return null;
    }


    /**
     * Does this exception report that the server has nothing at the requested URL?  The REST client connector
     * reports every unsuccessful HTTP status with the same exception, and the status only appears in its message.
     *
     * @param error exception from the REST client connector
     * @return boolean
     */
    static boolean isNotFound(Throwable error)
    {
        final String notFoundMarker = "unsuccessful HTTP status 404";

        Throwable nextError = error;

        while (nextError != null)
        {
            if ((nextError.getMessage() != null) && (nextError.getMessage().contains(notFoundMarker)))
            {
                return true;
            }

            nextError = (nextError.getCause() == nextError) ? null : nextError.getCause();
        }

        return false;
    }


    /**
     * Issue a GET REST call that returns a response object.
     *
     * @param <T> return type
     * @param methodName  name of the method being called.
     * @param returnClass class of the response object.
     * @param urlTemplate template of the URL for the REST API call with place-holders for the parameters.
     * @param params      a list of parameters that are slotted into the url template.
     *
     * @return response object
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected  <T> T callGetRESTCall(String    methodName,
                                     Class<T>  returnClass,
                                     String    urlTemplate,
                                     Object... params) throws PropertyServerException
    {
        try
        {
            return clientConnector.callGetRESTCall(methodName, returnClass, urlTemplate, params);
        }
        catch (Exception error)
        {
            logRESTCallException(methodName, error);
        }

        return null;
    }

    /**
     * Issue a POST REST call that returns a response object.  This is typically a create, update, or find with
     * complex parameters.
     *
     * @param <T> return type
     * @param methodName  name of the method being called.
     * @param returnClass class of the response object.
     * @param urlTemplate  template of the URL for the REST API call with place-holders for the parameters.
     * @param requestBody request body for the request.
     *
     * @return response object
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected <T> T callPostRESTCallNoParams(String    methodName,
                                             Class<T>  returnClass,
                                             String    urlTemplate,
                                             Object    requestBody) throws PropertyServerException
    {
        try
        {
            return clientConnector.callPostRESTCallNoParams(methodName, returnClass, urlTemplate, requestBody);
        }
        catch (Exception error)
        {
            logRESTCallException(methodName, error);
        }

        return null;
    }


    /**
     * Issue a POST REST call that returns a response object.  This is typically a create, update, or find with
     * complex parameters.
     *
     * @param <T> return type
     * @param methodName  name of the method being called.
     * @param returnClass class of the response object.
     * @param urlTemplate  template of the URL for the REST API call with place-holders for the parameters.
     * @param requestBody request body for the request.
     * @param params  a list of parameters that are slotted into the url template.
     *
     * @return response object
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected  <T> T callPostRESTCall(String    methodName,
                                      Class<T>  returnClass,
                                      String    urlTemplate,
                                      Object    requestBody,
                                      Object... params) throws PropertyServerException
    {
        try
        {
            return clientConnector.callPostRESTCall(methodName, returnClass, urlTemplate, requestBody, params);
        }
        catch (Exception error)
        {
            logRESTCallException(methodName, error);
        }

        return null;
    }

    /**
     * Issue a PUT REST call that returns a response object.  This is typically an update.
     *
     * @param <T> return type
     * @param methodName  name of the method being called.
     * @param returnClass class of the response object.
     * @param urlTemplate  template of the URL for the REST API call with place-holders for the parameters.
     * @param requestBody request body for the request.
     * @param params  a list of parameters that are slotted into the url template.
     *
     * @return response object
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected  <T> T callPutRESTCall(String    methodName,
                                     Class<T>  returnClass,
                                     String    urlTemplate,
                                     Object    requestBody,
                                     Object... params) throws PropertyServerException
    {
        try
        {
            return clientConnector.callPutRESTCall(methodName, returnClass, urlTemplate, requestBody, params);
        }
        catch (Exception error)
        {
            logRESTCallException(methodName, error);
        }

        return null;
    }

    /**
     * Issue a Delete REST call that returns a response object.
     *
     * @param <T> return type
     * @param methodName  name of the method being called.
     * @param returnClass class of the response object.
     * @param urlTemplate template of the URL for the REST API call with place-holders for the parameters.
     * @param params      a list of parameters that are slotted into the url template.
     *
     * @return response object
     * @throws PropertyServerException something went wrong with the REST call stack.
     */
    protected  <T> T callDeleteRESTCall(String    methodName,
                                        Class<T>  returnClass,
                                        String    urlTemplate,
                                        Object... params) throws PropertyServerException
    {
        try
        {
            return clientConnector.callDeleteRESTCall(methodName, returnClass, urlTemplate, null, params);
        }
        catch (Exception error)
        {
            logRESTCallException(methodName, error);
        }

        return null;
    }


    /**
     * Provide detailed logging for exceptions.
     *
     * @param methodName calling method
     * @param error resulting exception
     * @throws PropertyServerException wrapping exception
     */
    private void logRESTCallException(String    methodName,
                                      Exception error) throws PropertyServerException
    {
        logExceptionRecord(methodName,
                           OpenAPIIntegrationConnectorAuditCode.CLIENT_SIDE_REST_API_ERROR.getMessageDefinition(methodName,
                                                                                                                serverName,
                                                                                                                url,
                                                                                                                error.getMessage()),
                           error);

        throw new PropertyServerException(OpenAPIIntegrationConnectorErrorCode.CLIENT_SIDE_REST_API_ERROR.getMessageDefinition(methodName,
                                                                                                              serverName,
                                                                                                                               url,
                                                                                                              error.getMessage()),
                                          this.getClass().getName(),
                                          methodName,
                                          error);
    }
}
