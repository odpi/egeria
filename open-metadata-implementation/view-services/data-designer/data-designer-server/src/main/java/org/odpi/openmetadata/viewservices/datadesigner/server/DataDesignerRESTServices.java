/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservices.datadesigner.server;


import org.odpi.openmetadata.commonservices.ffdc.RESTCallLogger;
import org.odpi.openmetadata.commonservices.ffdc.RESTCallToken;
import org.odpi.openmetadata.commonservices.ffdc.RESTExceptionHandler;
import org.odpi.openmetadata.commonservices.ffdc.rest.*;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AssetHandler;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.DataValueSpecificationHandler;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.DataFieldHandler;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.DataStructureHandler;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.FolderLayoutHandler;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportTypeInstanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ReportRunOfProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.*;
import org.odpi.openmetadata.tokencontroller.TokenController;
import org.slf4j.LoggerFactory;


/**
 * The DataDesignerRESTServices provides the server-side implementation of the Data Designer Open Metadata
 * View Service (OMVS).  This interface provides access to data fields, data structures and data value specifications.
 */
public class DataDesignerRESTServices extends TokenController
{
    private static final DataDesignerInstanceHandler instanceHandler = new DataDesignerInstanceHandler();

    private static final RESTExceptionHandler restExceptionHandler = new RESTExceptionHandler();

    private static final RESTCallLogger restCallLogger = new RESTCallLogger(LoggerFactory.getLogger(DataDesignerRESTServices.class),
                                                                            instanceHandler.getServiceName());

    /**
     * Default constructor
     */
    public DataDesignerRESTServices()
    {
    }


    /**
     * Create a data structure.
     *
     * @param serverName                 name of called server.
     * @param requestBody             properties for the data structure.
     *
     * @return unique identifier of the newly created element
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createDataStructure(String                serverName,
                                            NewElementRequestBody requestBody)
    {
        final String methodName = "createDataStructure";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

                if (requestBody.getProperties() instanceof DataStructureProperties dataStructureProperties)
                {
                    response.setGUID(handler.createDataStructure(userId,
                                                                 requestBody,
                                                                 requestBody.getInitialClassifications(),
                                                                 dataStructureProperties,
                                                                 requestBody.getParentRelationshipProperties()));
                }
                else if (requestBody.getProperties() == null)
                {
                    response.setGUID(handler.createDataStructure(userId,
                                                                 requestBody,
                                                                 requestBody.getInitialClassifications(),
                                                                 null,
                                                                 requestBody.getParentRelationshipProperties()));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataStructureProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a new metadata element to represent a data structure using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName             calling user
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public GUIDResponse createDataStructureFromTemplate(String              serverName,
                                                        TemplateRequestBody requestBody)
    {
        final String methodName = "createDataStructureFromTemplate";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

                response.setGUID(handler.createDataStructureFromTemplate(userId,
                                                                         requestBody,
                                                                         requestBody.getTemplateGUID(),
                                                                         requestBody.getReplacementProperties(),
                                                                         requestBody.getReplacementClassifications(),
                                                                         requestBody.getPlaceholderPropertyValues(),
                                                                         requestBody.getParentRelationshipProperties()));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Update the properties of a data structure.
     *
     * @param serverName         name of called server.
     * @param dataStructureGUID unique identifier of the data structure (returned from create)
     * @param requestBody     properties for the new element.
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public BooleanResponse updateDataStructure(String                   serverName,
                                               String                   dataStructureGUID,
                                               UpdateElementRequestBody requestBody)
    {
        final String methodName = "updateDataStructure";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        BooleanResponse response = new BooleanResponse();
        AuditLog        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

                if (requestBody.getProperties() instanceof DataStructureProperties dataStructureProperties)
                {
                    response.setFlag(handler.updateDataStructure(userId,
                                                                 dataStructureGUID,
                                                                 requestBody,
                                                                 dataStructureProperties));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataStructureProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data field to a data structure.
     *
     * @param serverName         name of called server
     * @param dataStructureGUID    unique identifier of the parent data structure.
     * @param dataFieldGUID    unique identifier of the nested data field.
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkMemberDataField(String                     serverName,
                                            String                     dataStructureGUID,
                                            String                     dataFieldGUID,
                                            NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkMemberDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof MemberDataFieldProperties memberDataFieldProperties)
                {
                    handler.linkMemberDataField(userId,
                                                dataStructureGUID,
                                                dataFieldGUID,
                                                requestBody,
                                                memberDataFieldProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkMemberDataField(userId,
                                                dataStructureGUID,
                                                dataFieldGUID,
                                                requestBody,
                                                null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(MemberDataFieldProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkMemberDataField(userId,
                                            dataStructureGUID,
                                            dataFieldGUID,
                                            requestBody,
                                            null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data field from a data structure.
     *
     * @param serverName         name of called server
     * @param dataStructureGUID    unique identifier of the parent data structure.
     * @param dataFieldGUID    unique identifier of the nested data field.
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachMemberDataField(String                        serverName,
                                              String                        dataStructureGUID,
                                              String                        dataFieldGUID,
                                              DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachMemberDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            handler.detachMemberDataField(userId, dataStructureGUID, dataFieldGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Delete a data structure.
     *
     * @param serverName         name of called server
     * @param dataStructureGUID  unique identifier of the element to delete
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse deleteDataStructure(String                   serverName,
                                            String                   dataStructureGUID,
                                            DeleteElementRequestBody requestBody)
    {
        final String methodName = "deleteDataStructure";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            handler.deleteDataStructure(userId, dataStructureGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data structure metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementsResponse getDataStructuresByName(String            serverName,
                                                                    FilterRequestBody requestBody)
    {
        final String methodName = "getDataStructuresByName";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.getDataStructuresByName(userId, requestBody.getFilter(), requestBody));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data structure metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param dataStructureGUID    unique identifier of the required element
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementResponse getDataStructureByGUID(String         serverName,
                                                                  String         dataStructureGUID,
                                                                  GetRequestBody requestBody)
    {
        final String methodName = "getDataStructureByGUID";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementResponse response = new OpenMetadataRootElementResponse();
        AuditLog                        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            response.setElement(handler.getDataStructureByGUID(userId, dataStructureGUID, requestBody));
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data structure metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementsResponse findDataStructures(String                  serverName,
                                                               SearchStringRequestBody requestBody)
    {
        final String methodName = "findDataStructures";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.findDataStructures(userId,
                                                                requestBody.getSearchString(),
                                                                requestBody));
            }
            else
            {
                response.setElements(handler.findDataStructures(userId,
                                                                null,
                                                                null));
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a data field.
     *
     * @param serverName                 name of called server.
     * @param requestBody             properties for the data field.
     *
     * @return unique identifier of the newly created element
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createDataField(String                serverName,
                                        NewElementRequestBody requestBody)
    {
        final String methodName = "createDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

                if (requestBody.getProperties() instanceof DataFieldProperties dataFieldProperties)
                {
                    response.setGUID(handler.createDataField(userId,
                                                             requestBody,
                                                             requestBody.getInitialClassifications(),
                                                             dataFieldProperties,
                                                             requestBody.getParentRelationshipProperties()));
                }
                else if (requestBody.getProperties() == null)
                {
                    response.setGUID(handler.createDataField(userId,
                                                             requestBody,
                                                             requestBody.getInitialClassifications(),
                                                             null,
                                                             requestBody.getParentRelationshipProperties()));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFieldProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a new metadata element to represent a data field using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName             calling user
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public GUIDResponse createDataFieldFromTemplate(String              serverName,
                                                    TemplateRequestBody requestBody)
    {
        final String methodName = "createDataFieldFromTemplate";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

                response.setGUID(handler.createDataFieldFromTemplate(userId,
                                                                     requestBody,
                                                                     requestBody.getTemplateGUID(),
                                                                     requestBody.getReplacementProperties(),
                                                                     requestBody.getReplacementClassifications(),
                                                                     requestBody.getPlaceholderPropertyValues(),
                                                                     requestBody.getParentRelationshipProperties()));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Update the properties of a data field.
     *
     * @param serverName         name of called server.
     * @param dataFieldGUID unique identifier of the data field (returned from create)
     * @param requestBody     properties for the new element.
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public BooleanResponse updateDataField(String                   serverName,
                                           String                   dataFieldGUID,
                                           UpdateElementRequestBody requestBody)
    {
        final String methodName = "updateDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        BooleanResponse response = new BooleanResponse();
        AuditLog        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

                if (requestBody.getProperties() instanceof DataFieldProperties dataFieldProperties)
                {
                    response.setFlag(handler.updateDataField(userId,
                                                             dataFieldGUID,
                                                             requestBody,
                                                             dataFieldProperties));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFieldProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Connect two data field as parent and child.
     *
     * @param serverName         name of called server
     * @param parentDataFieldGUID  unique identifier of the parent data field
     * @param nestedDataFieldGUID      unique identifier of the child data field
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkNestedDataFields(String                     serverName,
                                             String                     parentDataFieldGUID,
                                             String                     nestedDataFieldGUID,
                                             NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkNestedDataFields";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof NestedDataFieldProperties nestedDataFieldProperties)
                {
                    handler.linkNestedDataFields(userId,
                                                 parentDataFieldGUID,
                                                 nestedDataFieldGUID,
                                                 requestBody,
                                                 nestedDataFieldProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkNestedDataFields(userId,
                                                 parentDataFieldGUID,
                                                 nestedDataFieldGUID,
                                                 requestBody,
                                                 null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(NestedDataFieldProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkNestedDataFields(userId,
                                             parentDataFieldGUID,
                                             nestedDataFieldGUID,
                                             null,
                                             null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach two data fields from one another.
     *
     * @param serverName         name of called server
     * @param parentDataFieldGUID  unique identifier of the first data field
     * @param nestedDataFieldGUID      unique identifier of the second data field
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachNestedDataFields(String                        serverName,
                                               String                        parentDataFieldGUID,
                                               String                        nestedDataFieldGUID,
                                               DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachNestedDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            handler.detachNestedDataFields(userId, parentDataFieldGUID, nestedDataFieldGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Delete a data field.
     *
     * @param serverName         name of called server
     * @param dataFieldGUID  unique identifier of the element to delete
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse deleteDataField(String                   serverName,
                                        String                   dataFieldGUID,
                                        DeleteElementRequestBody requestBody)
    {
        final String methodName = "deleteDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            handler.deleteDataField(userId, dataFieldGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data field metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementsResponse getDataFieldsByName(String            serverName,
                                                                FilterRequestBody requestBody)
    {
        final String methodName = "getDataFieldsByName";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.getDataFieldsByName(userId, requestBody.getFilter(), requestBody));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data field metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementsResponse findDataFields(String                  serverName,
                                                           SearchStringRequestBody requestBody)
    {
        final String methodName = "findDataFields";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.findDataFields(userId,
                                                            requestBody.getSearchString(),
                                                            requestBody));
            }
            else
            {
                response.setElements(handler.findDataFields(userId, null, null));
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data field metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param dataFieldGUID    unique identifier of the required element
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementResponse getDataFieldByGUID(String         serverName,
                                                              String         dataFieldGUID,
                                                              GetRequestBody requestBody)
    {
        final String methodName = "getDataFieldByGUID";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementResponse response = new OpenMetadataRootElementResponse();
        AuditLog                        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            response.setElement(handler.getDataFieldByGUID(userId, dataFieldGUID, requestBody));
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }



    /**
     * Create a data value specification.
     *
     * @param serverName                 name of called server.
     * @param requestBody             properties for the data value specification.
     *
     * @return unique identifier of the newly created element
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createDataValueSpecification(String                serverName,
                                        NewElementRequestBody requestBody)
    {
        final String methodName = "createDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

                if (requestBody.getProperties() instanceof DataValueSpecificationProperties dataValueSpecificationProperties)
                {
                    response.setGUID(handler.createDataValueSpecification(userId,
                                                                          requestBody,
                                                                          requestBody.getInitialClassifications(),
                                                                          dataValueSpecificationProperties,
                                                                          requestBody.getParentRelationshipProperties()));
                }
                else if (requestBody.getProperties() == null)
                {
                    response.setGUID(handler.createDataValueSpecification(userId,
                                                                          requestBody,
                                                                          requestBody.getInitialClassifications(),
                                                                          null,
                                                                          requestBody.getParentRelationshipProperties()));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataValueSpecificationProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a new metadata element to represent a data value specification using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName             calling user
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public GUIDResponse createDataValueSpecificationFromTemplate(String              serverName,
                                                    TemplateRequestBody requestBody)
    {
        final String methodName = "createDataValueSpecificationFromTemplate";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

                response.setGUID(handler.createDataValueSpecificationFromTemplate(userId,
                                                                                  requestBody,
                                                                                  requestBody.getTemplateGUID(),
                                                                                  requestBody.getReplacementProperties(),
                                                                                  requestBody.getReplacementClassifications(),
                                                                                  requestBody.getPlaceholderPropertyValues(),
                                                                                  requestBody.getParentRelationshipProperties()));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Update the properties of a data value specification.
     *
     * @param serverName         name of called server.
     * @param dataValueSpecificationGUID unique identifier of the data value specification (returned from create)
     * @param requestBody     properties for the new element.
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public BooleanResponse updateDataValueSpecification(String                   serverName,
                                           String                   dataValueSpecificationGUID,
                                           UpdateElementRequestBody requestBody)
    {
        final String methodName = "updateDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        BooleanResponse response = new BooleanResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            if (requestBody != null)
            {
                DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

                if (requestBody.getProperties() instanceof DataValueSpecificationProperties dataValueSpecificationProperties)
                {
                    response.setFlag(handler.updateDataValueSpecification(userId,
                                                             dataValueSpecificationGUID,
                                                             requestBody,
                                                             dataValueSpecificationProperties));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataValueSpecificationProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Connect two data classes to show that one is used by the other when it is validating (typically a complex data item).
     *
     * @param serverName         name of called server
     * @param parentDataClassGUID  unique identifier of the first data class
     * @param childDataClassGUID      unique identifier of the second data class
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkNestedDataClass(String                  serverName,
                                            String                  parentDataClassGUID,
                                            String                  childDataClassGUID,
                                            NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkNestedDataClass";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataClassCompositionProperties dataClassCompositionProperties)
                {
                    handler.linkNestedDataClass(userId,
                                                parentDataClassGUID,
                                                childDataClassGUID,
                                                requestBody,
                                                dataClassCompositionProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkNestedDataClass(userId,
                                                parentDataClassGUID,
                                                childDataClassGUID,
                                                requestBody,
                                                null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataClassCompositionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkNestedDataClass(userId,
                                            parentDataClassGUID,
                                            childDataClassGUID,
                                            null,
                                            null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach two nested data value specifications from one another.
     *
     * @param serverName         name of called server
     * @param parentDataClassGUID  unique identifier of the first data class
     * @param childDataClassGUID      unique identifier of the second data class
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachNestedDataClass(String                        serverName,
                                              String                        parentDataClassGUID,
                                              String                        childDataClassGUID,
                                              DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachNestedDataClass";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.detachNestedDataClass(userId, parentDataClassGUID, childDataClassGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Connect two data value specifications to show that one provides a more specialist evaluation.
     *
     * @param serverName         name of called server
     * @param parentDataValueSpecificationGUID  unique identifier of the first data value specification
     * @param childDataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkSpecializedDataValueSpecification(String                     serverName,
                                                              String                     parentDataValueSpecificationGUID,
                                                              String                     childDataValueSpecificationGUID,
                                                              NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkSpecializedDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataValueHierarchyProperties dataValueHierarchyProperties)
                {
                    handler.linkSpecializedDataValueSpecification(userId,
                                                     parentDataValueSpecificationGUID,
                                                     childDataValueSpecificationGUID,
                                                     requestBody,
                                                     dataValueHierarchyProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkSpecializedDataValueSpecification(userId,
                                                     parentDataValueSpecificationGUID,
                                                     childDataValueSpecificationGUID,
                                                     requestBody,
                                                     null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataValueHierarchyProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkSpecializedDataValueSpecification(userId,
                                                 parentDataValueSpecificationGUID,
                                                 childDataValueSpecificationGUID,
                                                 null,
                                                 null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach two data value specifications from one another.
     *
     * @param serverName         name of called server
     * @param parentDataValueSpecificationGUID  unique identifier of the first data value specification
     * @param childDataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachSpecializedDataValueSpecification(String                        serverName,
                                                                String                        parentDataValueSpecificationGUID,
                                                                String                        childDataValueSpecificationGUID,
                                                                DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachSpecializedDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.detachSpecializedDataValueSpecification(userId, parentDataValueSpecificationGUID, childDataValueSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }



    /**
     * Connect an element to a data value specification that describes the data associated with this element.
     *
     * @param serverName         name of called server
     * @param elementGUID  unique identifier of the first data value specification
     * @param dataValueSpecificationGUID      unique identifier of the second data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse assignDataValueSpecification(String                     serverName,
                                                     String                     elementGUID,
                                                     String                     dataValueSpecificationGUID,
                                                     NewRelationshipRequestBody requestBody)
    {
        final String methodName = "assignDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataValueAssignmentProperties dataValueAssignmentProperties)
                {
                    handler.linkDataValueAssignment(userId,
                                                    elementGUID,
                                                    dataValueSpecificationGUID,
                                                    requestBody,
                                                    dataValueAssignmentProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkSpecializedDataValueSpecification(userId,
                                                                  elementGUID,
                                                                  dataValueSpecificationGUID,
                                                                  requestBody,
                                                                  null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataValueHierarchyProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkSpecializedDataValueSpecification(userId,
                                                              elementGUID,
                                                              dataValueSpecificationGUID,
                                                              null,
                                                              null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach an element from one of its assigned data value specifications.
     *
     * @param serverName         name of called server
     * @param elementGUID  unique identifier of the element
     * @param dataValueSpecificationGUID      unique identifier of the  data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachDataValueSpecificationAssignment(String                        serverName,
                                                                String                        elementGUID,
                                                                String                        dataValueSpecificationGUID,
                                                                DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachDataValueSpecificationAssignment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.detachDataValueAssignment(userId, elementGUID, dataValueSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Delete a data value specification.
     *
     * @param serverName         name of called server
     * @param dataValueSpecificationGUID  unique identifier of the element to delete
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse deleteDataValueSpecification(String                   serverName,
                                        String                   dataValueSpecificationGUID,
                                        DeleteElementRequestBody requestBody)
    {
        final String methodName = "deleteDataValueSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.deleteDataValueSpecification(userId, dataValueSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data value specification metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementsResponse getDataValueSpecificationsByName(String            serverName,
                                                                 FilterRequestBody requestBody)
    {
        final String methodName = "getDataValueSpecificationsByName";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.getDataValueSpecificationsByName(userId, requestBody.getFilter(), requestBody));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data value specification metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementsResponse findDataValueSpecifications(String                  serverName,
                                                            SearchStringRequestBody requestBody)
    {
        final String methodName = "findDataValueSpecifications";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.findDataValueSpecifications(userId,
                                                             requestBody.getSearchString(),
                                                             requestBody));
            }
            else
            {
                response.setElements(handler.findDataValueSpecifications(userId,
                                                             null,
                                                             null));
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data value specification metadata elements that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param dataValueSpecificationGUID    unique identifier of the required element
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElementResponse getDataValueSpecificationByGUID(String         serverName,
                                                              String         dataValueSpecificationGUID,
                                                              GetRequestBody requestBody)
    {
        final String methodName = "getDataValueSpecificationByGUID";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementResponse response = new OpenMetadataRootElementResponse();
        AuditLog                        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            response.setElement(handler.getDataValueSpecificationByGUID(userId, dataValueSpecificationGUID, requestBody));
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Connect an element that is part of a data design to a data value specification to show that the data value specification should be used
     * as the specification for the data values when interpreting the data definition.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param dataValueSpecificationGUID          unique identifier of the data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkDataValueSpecificationDefinition(String                     serverName,
                                                             String                     dataDefinitionGUID,
                                                             String                     dataValueSpecificationGUID,
                                                             NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkDataValueSpecificationDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataValueDefinitionProperties dataValueDefinitionProperties)
                {
                    handler.linkDataValueDefinition(userId,
                                                    dataDefinitionGUID,
                                                    dataValueSpecificationGUID,
                                                    requestBody,
                                                    dataValueDefinitionProperties);
                }
                else if (requestBody.getProperties() != null)
                {
                    handler.linkDataValueDefinition(userId,
                                                    dataDefinitionGUID,
                                                    dataValueSpecificationGUID,
                                                    requestBody,
                                                    null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataValueDefinitionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkDataValueDefinition(userId,
                                                dataDefinitionGUID,
                                                dataValueSpecificationGUID,
                                                null,
                                                null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data definition from a data value specification.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param dataValueSpecificationGUID          unique identifier of the data value specification
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachDataValueSpecificationDefinition(String                        serverName,
                                                  String                        dataDefinitionGUID,
                                                  String                        dataValueSpecificationGUID,
                                                  DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachDataValueSpecificationDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.detachDataValueDefinition(userId, dataDefinitionGUID, dataValueSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Connect an element that is part of a data design to a glossary term to show that the term should be used
     * as the semantic definition for the data values when interpreting the data definition.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param glossaryTermGUID       unique identifier of the glossary term
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkSemanticDefinition(String                     serverName,
                                               String                     dataDefinitionGUID,
                                               String                     glossaryTermGUID,
                                               NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkSemanticDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof SemanticDefinitionProperties semanticDefinitionProperties)
                {
                    handler.linkSemanticDefinition(userId,
                                                   dataDefinitionGUID,
                                                   glossaryTermGUID,
                                                   requestBody,
                                                   semanticDefinitionProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkSemanticDefinition(userId,
                                                   dataDefinitionGUID,
                                                   glossaryTermGUID,
                                                   requestBody,
                                                   null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(SemanticDefinitionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkSemanticDefinition(userId,
                                               dataDefinitionGUID,
                                               glossaryTermGUID,
                                               null,
                                               null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data definition from a glossary term.
     *
     * @param serverName         name of called server
     * @param dataDefinitionGUID     unique identifier of the data design element (eg data field) that uses the data value specification
     * @param glossaryTermGUID       unique identifier of the glossary term
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachSemanticDefinition(String                        serverName,
                                                 String                        dataDefinitionGUID,
                                                 String                        glossaryTermGUID,
                                                 DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachSemanticDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            handler.detachSemanticDefinition(userId, dataDefinitionGUID, glossaryTermGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Connect a certification type to a data structure to guide the survey action service (that checks the data
     * quality of a data resource as part of certifying it with the supplied certification type) to the definition
     * of the data structure to use as a specification of how the data should be both structured and (if
     * data value specifications are attached to the associated data fields using the DataValueSpecificationDefinition relationship)
     * contain the valid values.
     *
     * @param serverName         name of called server
     * @param certificationTypeGUID  unique identifier of the certification type
     * @param dataStructureGUID      unique identifier of the data structure
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkCertificationTypeToDataStructure(String                     serverName,
                                                             String                     certificationTypeGUID,
                                                             String                     dataStructureGUID,
                                                             NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkCertificationTypeToDataStructure";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);
            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataStructureDefinitionProperties dataStructureDefinitionProperties)
                {
                    handler.linkCertificationTypeToDataStructure(userId,
                                                                 certificationTypeGUID,
                                                                 dataStructureGUID,
                                                                 requestBody,
                                                                 dataStructureDefinitionProperties);
                }
                else if (requestBody.getProperties() != null)
                {
                    handler.linkCertificationTypeToDataStructure(userId,
                                                                 certificationTypeGUID,
                                                                 dataStructureGUID,
                                                                 requestBody,
                                                                 null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataStructureDefinitionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkCertificationTypeToDataStructure(userId,
                                                             certificationTypeGUID,
                                                             dataStructureGUID,
                                                             null,
                                                             null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data structure from a certification type.
     *
     * @param serverName         name of called server
     * @param certificationTypeGUID  unique identifier of the certification type
     * @param dataStructureGUID      unique identifier of the data structure
     * @param requestBody  description of the relationship.
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is null or invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachCertificationTypeToDataStructure(String                        serverName,
                                                               String                        certificationTypeGUID,
                                                               String                        dataStructureGUID,
                                                               DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachCertificationTypeToDataStructure";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            handler.detachCertificationTypeToDataStructure(userId, certificationTypeGUID, dataStructureGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /*
     * =====================================================================================================================
     * Data field and data structure relationships
     */

    /**
     * Attach a data field to another data field that it is linked to.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldOneGUID unique identifier of the data field that the link is from
     * @param dataFieldTwoGUID unique identifier of the data field that the link is to
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkLinkedDataField(String                     serverName,
                                            String                     dataFieldOneGUID,
                                            String                     dataFieldTwoGUID,
                                            NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkLinkedDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkLinkedDataField(userId, dataFieldOneGUID, dataFieldTwoGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof LinkedDataFieldProperties properties)
            {
                handler.linkLinkedDataField(userId, dataFieldOneGUID, dataFieldTwoGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkLinkedDataField(userId, dataFieldOneGUID, dataFieldTwoGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(LinkedDataFieldProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data field from another data field that it was linked to.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldOneGUID unique identifier of the data field that the link is from
     * @param dataFieldTwoGUID unique identifier of the data field that the link is to
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachLinkedDataField(String                        serverName,
                                              String                        dataFieldOneGUID,
                                              String                        dataFieldTwoGUID,
                                              DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachLinkedDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            handler.detachLinkedDataField(userId, dataFieldOneGUID, dataFieldTwoGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data field to the schema attribute that implements it.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldGUID unique identifier of the data field
     * @param schemaAttributeGUID unique identifier of the equivalent schema attribute
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkSchemaAttributeDefinition(String                     serverName,
                                                      String                     dataFieldGUID,
                                                      String                     schemaAttributeGUID,
                                                      NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkSchemaAttributeDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkSchemaAttributeDefinition(userId, dataFieldGUID, schemaAttributeGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof SchemaAttributeDefinitionProperties properties)
            {
                handler.linkSchemaAttributeDefinition(userId, dataFieldGUID, schemaAttributeGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkSchemaAttributeDefinition(userId, dataFieldGUID, schemaAttributeGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(SchemaAttributeDefinitionProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data field from the schema attribute that implemented it.
     *
     * @param serverName name of the server to route the request to
     * @param dataFieldGUID unique identifier of the data field
     * @param schemaAttributeGUID unique identifier of the equivalent schema attribute
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachSchemaAttributeDefinition(String                        serverName,
                                                        String                        dataFieldGUID,
                                                        String                        schemaAttributeGUID,
                                                        DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachSchemaAttributeDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataFieldHandler handler = instanceHandler.getDataFieldHandler(userId, serverName, methodName);

            handler.detachSchemaAttributeDefinition(userId, dataFieldGUID, schemaAttributeGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data structure to the schema type that implements it.
     *
     * @param serverName name of the server to route the request to
     * @param dataStructureGUID unique identifier of the data structure
     * @param schemaTypeGUID unique identifier of the equivalent schema type
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkSchemaTypeDefinition(String                     serverName,
                                                 String                     dataStructureGUID,
                                                 String                     schemaTypeGUID,
                                                 NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkSchemaTypeDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkSchemaTypeDefinition(userId, dataStructureGUID, schemaTypeGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof SchemaTypeDefinitionProperties properties)
            {
                handler.linkSchemaTypeDefinition(userId, dataStructureGUID, schemaTypeGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkSchemaTypeDefinition(userId, dataStructureGUID, schemaTypeGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(SchemaTypeDefinitionProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data structure from the schema type that implemented it.
     *
     * @param serverName name of the server to route the request to
     * @param dataStructureGUID unique identifier of the data structure
     * @param schemaTypeGUID unique identifier of the equivalent schema type
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachSchemaTypeDefinition(String                        serverName,
                                                   String                        dataStructureGUID,
                                                   String                        schemaTypeGUID,
                                                   DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachSchemaTypeDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataStructureHandler handler = instanceHandler.getDataStructureHandler(userId, serverName, methodName);

            handler.detachSchemaTypeDefinition(userId, dataStructureGUID, schemaTypeGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a measurement specification to the data field that describes the basis for the measurement - for example, the denominator for a percentage.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkBasisDataField(String                     serverName,
                                String                     measurementSpecificationGUID,
                                String                     dataFieldGUID,
                                NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkBasisDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkBasisDataField(userId, measurementSpecificationGUID, dataFieldGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof BasisDataFieldProperties properties)
            {
                handler.linkBasisDataField(userId, measurementSpecificationGUID, dataFieldGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkBasisDataField(userId, measurementSpecificationGUID, dataFieldGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(BasisDataFieldProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a measurement specification from the data field that describes the basis for the measurement.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachBasisDataField(String                        serverName,
                                  String                        measurementSpecificationGUID,
                                  String                        dataFieldGUID,
                                  DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachBasisDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.detachBasisDataField(userId, measurementSpecificationGUID, dataFieldGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a measurement specification to the data field that describes the time of the measurement.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkAsOfDataField(String                     serverName,
                                String                     measurementSpecificationGUID,
                                String                     dataFieldGUID,
                                NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkAsOfDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkAsOfDataField(userId, measurementSpecificationGUID, dataFieldGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof AsOfDataFieldProperties properties)
            {
                handler.linkAsOfDataField(userId, measurementSpecificationGUID, dataFieldGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkAsOfDataField(userId, measurementSpecificationGUID, dataFieldGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(AsOfDataFieldProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a measurement specification from the data field that describes the time of the measurement.
     *
     * @param serverName name of the server to route the request to
     * @param measurementSpecificationGUID unique identifier of the measurement specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachAsOfDataField(String                        serverName,
                                  String                        measurementSpecificationGUID,
                                  String                        dataFieldGUID,
                                  DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachAsOfDataField";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            DataValueSpecificationHandler handler = instanceHandler.getDataValueSpecificationHandler(userId, serverName, methodName);

            handler.detachAsOfDataField(userId, measurementSpecificationGUID, dataFieldGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a report type to a report that was generated using this type.
     *
     * @param serverName name of the server to route the request to
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkReportTypeInstance(String                     serverName,
                                String                     reportTypeGUID,
                                String                     reportGUID,
                                NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkReportTypeInstance";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            AssetHandler handler = instanceHandler.getAssetHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkReportTypeInstance(userId, reportTypeGUID, reportGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof ReportTypeInstanceProperties properties)
            {
                handler.linkReportTypeInstance(userId, reportTypeGUID, reportGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkReportTypeInstance(userId, reportTypeGUID, reportGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(ReportTypeInstanceProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a report type from a report that was generated using this type.
     *
     * @param serverName name of the server to route the request to
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachReportTypeInstance(String                        serverName,
                                  String                        reportTypeGUID,
                                  String                        reportGUID,
                                  DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachReportTypeInstance";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            AssetHandler handler = instanceHandler.getAssetHandler(userId, serverName, methodName);

            handler.detachReportTypeInstance(userId, reportTypeGUID, reportGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a results set to a report that was generated from it.
     *
     * @param serverName name of the server to route the request to
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param requestBody properties for the relationship
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse linkReportRunOf(String                     serverName,
                                String                     resultsSetGUID,
                                String                     reportGUID,
                                NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkReportRunOf";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            AssetHandler handler = instanceHandler.getAssetHandler(userId, serverName, methodName);

            if (requestBody == null)
            {
                handler.linkReportRunOf(userId, resultsSetGUID, reportGUID, null, null);
            }
            else if (requestBody.getProperties() instanceof ReportRunOfProperties properties)
            {
                handler.linkReportRunOf(userId, resultsSetGUID, reportGUID, requestBody, properties);
            }
            else if (requestBody.getProperties() == null)
            {
                handler.linkReportRunOf(userId, resultsSetGUID, reportGUID, requestBody, null);
            }
            else
            {
                restExceptionHandler.handleInvalidPropertiesObject(ReportRunOfProperties.class.getName(), methodName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a results set from a report that was generated from it.
     *
     * @param serverName name of the server to route the request to
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param requestBody delete options
     *
     * @return void or
     * InvalidParameterException  one of the parameters is invalid
     * UserNotAuthorizedException the user is not authorized to issue this request
     * PropertyServerException    a problem reported in the open metadata server(s)
     */
    public VoidResponse detachReportRunOf(String                        serverName,
                                  String                        resultsSetGUID,
                                  String                        reportGUID,
                                  DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachReportRunOf";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            AssetHandler handler = instanceHandler.getAssetHandler(userId, serverName, methodName);

            handler.detachReportRunOf(userId, resultsSetGUID, reportGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a data folder layout specification.
     *
     * @param serverName name of called server
     * @param requestBody properties for the data folder layout specification
     *
     * @return unique identifier of the newly created element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createDataFolderLayoutSpecification(String                serverName,
                                                            NewElementRequestBody requestBody)
    {
        final String methodName = "createDataFolderLayoutSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataFolderLayoutSpecificationProperties dataFolderLayoutSpecificationProperties)
                {
                    response.setGUID(handler.createDataFolderLayoutSpecification(userId,
                                                                                 requestBody,
                                                                                 requestBody.getInitialClassifications(),
                                                                                 dataFolderLayoutSpecificationProperties,
                                                                                 requestBody.getParentRelationshipProperties()));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFolderLayoutSpecificationProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a new metadata element to represent a data folder layout specification using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName name of called server
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createDataFolderLayoutSpecificationFromTemplate(String              serverName,
                                                                        TemplateRequestBody requestBody)
    {
        final String methodName = "createDataFolderLayoutSpecificationFromTemplate";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setGUID(handler.createDataFolderLayoutSpecificationFromTemplate(userId,
                                                                                         requestBody,
                                                                                         requestBody.getTemplateGUID(),
                                                                                         requestBody.getReplacementProperties(),
                                                                                         requestBody.getReplacementClassifications(),
                                                                                         requestBody.getPlaceholderPropertyValues(),
                                                                                         requestBody.getParentRelationshipProperties()));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Update the properties of a data folder layout specification.
     *
     * @param serverName name of called server
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification (returned from create)
     * @param requestBody properties for the element
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public BooleanResponse updateDataFolderLayoutSpecification(String                   serverName,
                                                               String                   dataFolderLayoutSpecificationGUID,
                                                               UpdateElementRequestBody requestBody)
    {
        final String methodName = "updateDataFolderLayoutSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        BooleanResponse response = new BooleanResponse();
        AuditLog        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataFolderLayoutSpecificationProperties dataFolderLayoutSpecificationProperties)
                {
                    response.setFlag(handler.updateDataFolderLayoutSpecification(userId,
                                                                                 dataFolderLayoutSpecificationGUID,
                                                                                 requestBody,
                                                                                 dataFolderLayoutSpecificationProperties));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFolderLayoutSpecificationProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Delete a data folder layout specification.
     *
     * @param serverName name of called server
     * @param dataFolderLayoutSpecificationGUID unique identifier of the element to delete
     * @param requestBody options for the delete
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse deleteDataFolderLayoutSpecification(String                   serverName,
                                                            String                   dataFolderLayoutSpecificationGUID,
                                                            DeleteElementRequestBody requestBody)
    {
        final String methodName = "deleteDataFolderLayoutSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.deleteDataFolderLayoutSpecification(userId, dataFolderLayoutSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Returns the list of data folder layout specifications with a particular name.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody name to search for
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElementsResponse getDataFolderLayoutSpecificationsByName(String            serverName,
                                                                                    FilterRequestBody requestBody)
    {
        final String methodName = "getDataFolderLayoutSpecificationsByName";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.getDataFolderLayoutSpecificationsByName(userId, requestBody.getFilter(), requestBody));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of data folder layout specifications that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElementsResponse findDataFolderLayoutSpecifications(String                  serverName,
                                                                               SearchStringRequestBody requestBody)
    {
        final String methodName = "findDataFolderLayoutSpecifications";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.findDataFolderLayoutSpecifications(userId, requestBody.getSearchString(), requestBody));
            }
            else
            {
                response.setElements(handler.findDataFolderLayoutSpecifications(userId, null, null));
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Return the properties of a specific data folder layout specification.
     *
     * @param serverName name of the service to route the request to
     * @param dataFolderLayoutSpecificationGUID unique identifier of the required element
     * @param requestBody options for the retrieve
     *
     * @return requested metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElementResponse getDataFolderLayoutSpecificationByGUID(String         serverName,
                                                                                  String         dataFolderLayoutSpecificationGUID,
                                                                                  GetRequestBody requestBody)
    {
        final String methodName = "getDataFolderLayoutSpecificationByGUID";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementResponse response = new OpenMetadataRootElementResponse();
        AuditLog                        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            response.setElement(handler.getDataFolderLayoutSpecificationByGUID(userId, dataFolderLayoutSpecificationGUID, requestBody));
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a path segment specification.
     *
     * @param serverName name of called server
     * @param requestBody properties for the path segment specification
     *
     * @return unique identifier of the newly created element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createPathSegmentSpecification(String                serverName,
                                                       NewElementRequestBody requestBody)
    {
        final String methodName = "createPathSegmentSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof PathSegmentSpecificationProperties pathSegmentSpecificationProperties)
                {
                    response.setGUID(handler.createPathSegmentSpecification(userId,
                                                                            requestBody,
                                                                            requestBody.getInitialClassifications(),
                                                                            pathSegmentSpecificationProperties,
                                                                            requestBody.getParentRelationshipProperties()));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(PathSegmentSpecificationProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Create a new metadata element to represent a path segment specification using an existing metadata element as a template.
     * The template defines additional classifications and relationships that should be added to the new element.
     *
     * @param serverName name of called server
     * @param requestBody properties that override the template
     *
     * @return unique identifier of the new metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public GUIDResponse createPathSegmentSpecificationFromTemplate(String              serverName,
                                                                   TemplateRequestBody requestBody)
    {
        final String methodName = "createPathSegmentSpecificationFromTemplate";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        GUIDResponse response = new GUIDResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setGUID(handler.createPathSegmentSpecificationFromTemplate(userId,
                                                                                    requestBody,
                                                                                    requestBody.getTemplateGUID(),
                                                                                    requestBody.getReplacementProperties(),
                                                                                    requestBody.getReplacementClassifications(),
                                                                                    requestBody.getPlaceholderPropertyValues(),
                                                                                    requestBody.getParentRelationshipProperties()));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Update the properties of a path segment specification.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification (returned from create)
     * @param requestBody properties for the element
     *
     * @return boolean or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public BooleanResponse updatePathSegmentSpecification(String                   serverName,
                                                          String                   pathSegmentSpecificationGUID,
                                                          UpdateElementRequestBody requestBody)
    {
        final String methodName = "updatePathSegmentSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        BooleanResponse response = new BooleanResponse();
        AuditLog        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof PathSegmentSpecificationProperties pathSegmentSpecificationProperties)
                {
                    response.setFlag(handler.updatePathSegmentSpecification(userId,
                                                                            pathSegmentSpecificationGUID,
                                                                            requestBody,
                                                                            pathSegmentSpecificationProperties));
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(PathSegmentSpecificationProperties.class.getName(), methodName);
                }
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Delete a path segment specification.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the element to delete
     * @param requestBody options for the delete
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse deletePathSegmentSpecification(String                   serverName,
                                                       String                   pathSegmentSpecificationGUID,
                                                       DeleteElementRequestBody requestBody)
    {
        final String methodName = "deletePathSegmentSpecification";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.deletePathSegmentSpecification(userId, pathSegmentSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Returns the list of path segment specifications with a particular name.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody name to search for
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElementsResponse getPathSegmentSpecificationsByName(String            serverName,
                                                                               FilterRequestBody requestBody)
    {
        final String methodName = "getPathSegmentSpecificationsByName";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.getPathSegmentSpecificationsByName(userId, requestBody.getFilter(), requestBody));
            }
            else
            {
                restExceptionHandler.handleNoRequestBody(userId, methodName, serverName);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Retrieve the list of path segment specifications that contain the search string.
     *
     * @param serverName name of the service to route the request to
     * @param requestBody string to find in the properties
     *
     * @return list of matching metadata elements or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElementsResponse findPathSegmentSpecifications(String                  serverName,
                                                                          SearchStringRequestBody requestBody)
    {
        final String methodName = "findPathSegmentSpecifications";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementsResponse response = new OpenMetadataRootElementsResponse();
        AuditLog                         auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                response.setElements(handler.findPathSegmentSpecifications(userId, requestBody.getSearchString(), requestBody));
            }
            else
            {
                response.setElements(handler.findPathSegmentSpecifications(userId, null, null));
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Return the properties of a specific path segment specification.
     *
     * @param serverName name of the service to route the request to
     * @param pathSegmentSpecificationGUID unique identifier of the required element
     * @param requestBody options for the retrieve
     *
     * @return requested metadata element or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElementResponse getPathSegmentSpecificationByGUID(String         serverName,
                                                                             String         pathSegmentSpecificationGUID,
                                                                             GetRequestBody requestBody)
    {
        final String methodName = "getPathSegmentSpecificationByGUID";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        OpenMetadataRootElementResponse response = new OpenMetadataRootElementResponse();
        AuditLog                        auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            response.setElement(handler.getPathSegmentSpecificationByGUID(userId, pathSegmentSpecificationGUID, requestBody));
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data folder layout specification to a path segment specification that it declares.
     *
     * @param serverName name of called server
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkPathGrammar(String                     serverName,
                                        String                     dataFolderLayoutSpecificationGUID,
                                        String                     pathSegmentSpecificationGUID,
                                        NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkPathGrammar";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof PathGrammarProperties pathGrammarProperties)
                {
                    handler.linkPathGrammar(userId,
                                            dataFolderLayoutSpecificationGUID,
                                            pathSegmentSpecificationGUID,
                                            requestBody,
                                            pathGrammarProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkPathGrammar(userId,
                                            dataFolderLayoutSpecificationGUID,
                                            pathSegmentSpecificationGUID,
                                            requestBody,
                                            null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(PathGrammarProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkPathGrammar(userId,
                                        dataFolderLayoutSpecificationGUID,
                                        pathSegmentSpecificationGUID,
                                        null,
                                        null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data folder layout specification from a path segment specification that it declares.
     *
     * @param serverName name of called server
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachPathGrammar(String                        serverName,
                                          String                        dataFolderLayoutSpecificationGUID,
                                          String                        pathSegmentSpecificationGUID,
                                          DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachPathGrammar";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachPathGrammar(userId, dataFolderLayoutSpecificationGUID, pathSegmentSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
     *
     * @param serverName name of called server
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkAllowedPathSegment(String                     serverName,
                                               String                     folderGUID,
                                               String                     pathSegmentSpecificationGUID,
                                               NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkAllowedPathSegment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof AllowedPathSegmentProperties allowedPathSegmentProperties)
                {
                    handler.linkAllowedPathSegment(userId,
                                                   folderGUID,
                                                   pathSegmentSpecificationGUID,
                                                   requestBody,
                                                   allowedPathSegmentProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkAllowedPathSegment(userId,
                                                   folderGUID,
                                                   pathSegmentSpecificationGUID,
                                                   requestBody,
                                                   null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(AllowedPathSegmentProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkAllowedPathSegment(userId,
                                               folderGUID,
                                               pathSegmentSpecificationGUID,
                                               null,
                                               null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is allowed directly inside it.
     *
     * @param serverName name of called server
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachAllowedPathSegment(String                        serverName,
                                                 String                        folderGUID,
                                                 String                        pathSegmentSpecificationGUID,
                                                 DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachAllowedPathSegment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachAllowedPathSegment(userId, folderGUID, pathSegmentSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
     *
     * @param serverName name of called server
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkRequiredPathSegment(String                     serverName,
                                                String                     folderGUID,
                                                String                     pathSegmentSpecificationGUID,
                                                NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkRequiredPathSegment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof RequiredPathSegmentProperties requiredPathSegmentProperties)
                {
                    handler.linkRequiredPathSegment(userId,
                                                    folderGUID,
                                                    pathSegmentSpecificationGUID,
                                                    requestBody,
                                                    requiredPathSegmentProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkRequiredPathSegment(userId,
                                                    folderGUID,
                                                    pathSegmentSpecificationGUID,
                                                    requestBody,
                                                    null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(RequiredPathSegmentProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkRequiredPathSegment(userId,
                                                folderGUID,
                                                pathSegmentSpecificationGUID,
                                                null,
                                                null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is required directly inside it.
     *
     * @param serverName name of called server
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachRequiredPathSegment(String                        serverName,
                                                  String                        folderGUID,
                                                  String                        pathSegmentSpecificationGUID,
                                                  DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachRequiredPathSegment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachRequiredPathSegment(userId, folderGUID, pathSegmentSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.
     *
     * @param serverName name of called server
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkUncheckedPathSegment(String                     serverName,
                                                 String                     folderGUID,
                                                 String                     pathSegmentSpecificationGUID,
                                                 NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkUncheckedPathSegment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof UncheckedPathSegmentProperties uncheckedPathSegmentProperties)
                {
                    handler.linkUncheckedPathSegment(userId,
                                                     folderGUID,
                                                     pathSegmentSpecificationGUID,
                                                     requestBody,
                                                     uncheckedPathSegmentProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkUncheckedPathSegment(userId,
                                                     folderGUID,
                                                     pathSegmentSpecificationGUID,
                                                     requestBody,
                                                     null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(UncheckedPathSegmentProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkUncheckedPathSegment(userId,
                                                 folderGUID,
                                                 pathSegmentSpecificationGUID,
                                                 null,
                                                 null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a folder in a data folder layout from a path segment specification that is not checked inside it.
     *
     * @param serverName name of called server
     * @param folderGUID unique identifier of the folder - the data folder layout specification for the top-level folder, or a directory path segment specification
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachUncheckedPathSegment(String                        serverName,
                                                   String                        folderGUID,
                                                   String                        pathSegmentSpecificationGUID,
                                                   DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachUncheckedPathSegment";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachUncheckedPathSegment(userId, folderGUID, pathSegmentSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a path segment specification to the data field that describes one of the tokens in its name pattern.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkPathSegmentToken(String                     serverName,
                                             String                     pathSegmentSpecificationGUID,
                                             String                     dataFieldGUID,
                                             NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkPathSegmentToken";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof PathSegmentTokenProperties pathSegmentTokenProperties)
                {
                    handler.linkPathSegmentToken(userId,
                                                 pathSegmentSpecificationGUID,
                                                 dataFieldGUID,
                                                 requestBody,
                                                 pathSegmentTokenProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkPathSegmentToken(userId,
                                                 pathSegmentSpecificationGUID,
                                                 dataFieldGUID,
                                                 requestBody,
                                                 null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(PathSegmentTokenProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkPathSegmentToken(userId,
                                             pathSegmentSpecificationGUID,
                                             dataFieldGUID,
                                             null,
                                             null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a path segment specification from a data field that describes one of the tokens in its name pattern.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataFieldGUID unique identifier of the data field
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachPathSegmentToken(String                        serverName,
                                               String                        pathSegmentSpecificationGUID,
                                               String                        dataFieldGUID,
                                               DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachPathSegmentToken";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachPathSegmentToken(userId, pathSegmentSpecificationGUID, dataFieldGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a path segment specification for a file to the data structure that describes the fields that the content of the file must have.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkPathSegmentContent(String                     serverName,
                                             String                     pathSegmentSpecificationGUID,
                                             String                     dataStructureGUID,
                                             NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkPathSegmentContent";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof PathSegmentContentProperties pathSegmentContentProperties)
                {
                    handler.linkPathSegmentContent(userId,
                                                 pathSegmentSpecificationGUID,
                                                 dataStructureGUID,
                                                 requestBody,
                                                 pathSegmentContentProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkPathSegmentContent(userId,
                                                 pathSegmentSpecificationGUID,
                                                 dataStructureGUID,
                                                 requestBody,
                                                 null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(PathSegmentContentProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkPathSegmentContent(userId,
                                             pathSegmentSpecificationGUID,
                                             dataStructureGUID,
                                             null,
                                             null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a path segment specification for a file from a data structure that describes the fields that the content of the file must have.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param dataStructureGUID unique identifier of the data structure
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachPathSegmentContent(String                        serverName,
                                               String                        pathSegmentSpecificationGUID,
                                               String                        dataStructureGUID,
                                               DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachPathSegmentContent";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachPathSegmentContent(userId, pathSegmentSpecificationGUID, dataStructureGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data field to a data value that is a value of the data field.
     *
     * @param serverName name of called server
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkDataFieldValue(String                     serverName,
                                           String                     dataFieldGUID,
                                           String                     dataValueGUID,
                                           NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkDataFieldValue";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataFieldValueProperties dataFieldValueProperties)
                {
                    handler.linkDataFieldValue(userId,
                                               dataFieldGUID,
                                               dataValueGUID,
                                               requestBody,
                                               dataFieldValueProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkDataFieldValue(userId,
                                               dataFieldGUID,
                                               dataValueGUID,
                                               requestBody,
                                               null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFieldValueProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkDataFieldValue(userId,
                                           dataFieldGUID,
                                           dataValueGUID,
                                           null,
                                           null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data field from a data value that is a value of the data field.
     *
     * @param serverName name of called server
     * @param dataFieldGUID unique identifier of the data field
     * @param dataValueGUID unique identifier of the data value
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachDataFieldValue(String                        serverName,
                                             String                        dataFieldGUID,
                                             String                        dataValueGUID,
                                             DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachDataFieldValue";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachDataFieldValue(userId, dataFieldGUID, dataValueGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data folder layout specification to a data folder layout specification that it extends.
     *
     * @param serverName name of called server
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkDataFolderLayoutExtension(String                     serverName,
                                                      String                     extensionSpecificationGUID,
                                                      String                     baseSpecificationGUID,
                                                      NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkDataFolderLayoutExtension";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataFolderLayoutExtensionProperties dataFolderLayoutExtensionProperties)
                {
                    handler.linkDataFolderLayoutExtension(userId,
                                                          extensionSpecificationGUID,
                                                          baseSpecificationGUID,
                                                          requestBody,
                                                          dataFolderLayoutExtensionProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkDataFolderLayoutExtension(userId,
                                                          extensionSpecificationGUID,
                                                          baseSpecificationGUID,
                                                          requestBody,
                                                          null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFolderLayoutExtensionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkDataFolderLayoutExtension(userId,
                                                      extensionSpecificationGUID,
                                                      baseSpecificationGUID,
                                                      null,
                                                      null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data folder layout specification from a data folder layout specification that it extends.
     *
     * @param serverName name of called server
     * @param extensionSpecificationGUID unique identifier of the data folder layout specification that extends the other
     * @param baseSpecificationGUID unique identifier of the data folder layout specification that is extended
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachDataFolderLayoutExtension(String                        serverName,
                                                        String                        extensionSpecificationGUID,
                                                        String                        baseSpecificationGUID,
                                                        DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachDataFolderLayoutExtension";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachDataFolderLayoutExtension(userId, extensionSpecificationGUID, baseSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.
     *
     * @param serverName name of called server
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkDataFolderLayoutDefinition(String                     serverName,
                                                       String                     governanceDefinitionGUID,
                                                       String                     dataFolderLayoutSpecificationGUID,
                                                       NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkDataFolderLayoutDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DataFolderLayoutDefinitionProperties dataFolderLayoutDefinitionProperties)
                {
                    handler.linkDataFolderLayoutDefinition(userId,
                                                           governanceDefinitionGUID,
                                                           dataFolderLayoutSpecificationGUID,
                                                           requestBody,
                                                           dataFolderLayoutDefinitionProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkDataFolderLayoutDefinition(userId,
                                                           governanceDefinitionGUID,
                                                           dataFolderLayoutSpecificationGUID,
                                                           requestBody,
                                                           null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DataFolderLayoutDefinitionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkDataFolderLayoutDefinition(userId,
                                                       governanceDefinitionGUID,
                                                       dataFolderLayoutSpecificationGUID,
                                                       null,
                                                       null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a governance definition from a data folder layout specification that it requires.
     *
     * @param serverName name of called server
     * @param governanceDefinitionGUID unique identifier of the governance definition, such as a layout standard rule
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachDataFolderLayoutDefinition(String                        serverName,
                                                         String                        governanceDefinitionGUID,
                                                         String                        dataFolderLayoutSpecificationGUID,
                                                         DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachDataFolderLayoutDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachDataFolderLayoutDefinition(userId, governanceDefinitionGUID, dataFolderLayoutSpecificationGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a data folder layout specification to a directory schema type whose path names were matched against it.
     *
     * @param serverName name of called server
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkDirectorySchemaTypeDefinition(String                     serverName,
                                                          String                     dataFolderLayoutSpecificationGUID,
                                                          String                     directorySchemaTypeGUID,
                                                          NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkDirectorySchemaTypeDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof DirectorySchemaTypeDefinitionProperties directorySchemaTypeDefinitionProperties)
                {
                    handler.linkDirectorySchemaTypeDefinition(userId,
                                                              dataFolderLayoutSpecificationGUID,
                                                              directorySchemaTypeGUID,
                                                              requestBody,
                                                              directorySchemaTypeDefinitionProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkDirectorySchemaTypeDefinition(userId,
                                                              dataFolderLayoutSpecificationGUID,
                                                              directorySchemaTypeGUID,
                                                              requestBody,
                                                              null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(DirectorySchemaTypeDefinitionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkDirectorySchemaTypeDefinition(userId,
                                                          dataFolderLayoutSpecificationGUID,
                                                          directorySchemaTypeGUID,
                                                          null,
                                                          null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a data folder layout specification from a directory schema type whose path names were matched against it.
     *
     * @param serverName name of called server
     * @param dataFolderLayoutSpecificationGUID unique identifier of the data folder layout specification
     * @param directorySchemaTypeGUID unique identifier of the directory schema type
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachDirectorySchemaTypeDefinition(String                        serverName,
                                                            String                        dataFolderLayoutSpecificationGUID,
                                                            String                        directorySchemaTypeGUID,
                                                            DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachDirectorySchemaTypeDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachDirectorySchemaTypeDefinition(userId, dataFolderLayoutSpecificationGUID, directorySchemaTypeGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Attach a path segment specification to a path segment attribute that describes files or directories that match it.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse linkPathSegmentDefinition(String                     serverName,
                                                  String                     pathSegmentSpecificationGUID,
                                                  String                     pathSegmentAttributeGUID,
                                                  NewRelationshipRequestBody requestBody)
    {
        final String methodName = "linkPathSegmentDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            if (requestBody != null)
            {
                if (requestBody.getProperties() instanceof PathSegmentDefinitionProperties pathSegmentDefinitionProperties)
                {
                    handler.linkPathSegmentDefinition(userId,
                                                      pathSegmentSpecificationGUID,
                                                      pathSegmentAttributeGUID,
                                                      requestBody,
                                                      pathSegmentDefinitionProperties);
                }
                else if (requestBody.getProperties() == null)
                {
                    handler.linkPathSegmentDefinition(userId,
                                                      pathSegmentSpecificationGUID,
                                                      pathSegmentAttributeGUID,
                                                      requestBody,
                                                      null);
                }
                else
                {
                    restExceptionHandler.handleInvalidPropertiesObject(PathSegmentDefinitionProperties.class.getName(), methodName);
                }
            }
            else
            {
                handler.linkPathSegmentDefinition(userId,
                                                  pathSegmentSpecificationGUID,
                                                  pathSegmentAttributeGUID,
                                                  null,
                                                  null);
            }
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }


    /**
     * Detach a path segment specification from a path segment attribute that describes files or directories that match it.
     *
     * @param serverName name of called server
     * @param pathSegmentSpecificationGUID unique identifier of the path segment specification
     * @param pathSegmentAttributeGUID unique identifier of the path segment attribute
     * @param requestBody properties for the request
     *
     * @return void or
     *  InvalidParameterException  one of the parameters is invalid.
     *  PropertyServerException    a problem retrieving information from the property server(s).
     *  UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public VoidResponse detachPathSegmentDefinition(String                        serverName,
                                                    String                        pathSegmentSpecificationGUID,
                                                    String                        pathSegmentAttributeGUID,
                                                    DeleteRelationshipRequestBody requestBody)
    {
        final String methodName = "detachPathSegmentDefinition";

        RESTCallToken token = restCallLogger.logRESTCall(serverName, methodName, requestBody);

        VoidResponse response = new VoidResponse();
        AuditLog     auditLog = null;

        try
        {
            String userId = super.getUser(instanceHandler.getServiceName(), methodName);

            restCallLogger.setUserId(token, userId);

            auditLog = instanceHandler.getAuditLog(userId, serverName, methodName);

            FolderLayoutHandler handler = instanceHandler.getFolderLayoutHandler(userId, serverName, methodName);

            handler.detachPathSegmentDefinition(userId, pathSegmentSpecificationGUID, pathSegmentAttributeGUID, requestBody);
        }
        catch (Throwable error)
        {
            restExceptionHandler.captureRuntimeExceptions(response, error, methodName, auditLog);
        }

        restCallLogger.logRESTCallReturn(token, response);
        return response;
    }
}
