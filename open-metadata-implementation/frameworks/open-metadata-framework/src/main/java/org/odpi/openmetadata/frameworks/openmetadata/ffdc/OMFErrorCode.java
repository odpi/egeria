/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project */
package org.odpi.openmetadata.frameworks.openmetadata.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.ExceptionMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.ExceptionMessageSet;

/**
 * The OMF error code is used to define first failure data capture (FFDC) for errors that occur when working with
 * OMF Components.  It is used in conjunction with the OMFCheckedException and OMFRuntimeException.
 * The 5 fields in the enum are:
 * <ul>
 *     <li>HTTP Error Code - for translating between REST and JAVA - Typically the numbers used are:</li>
 *     <li><ul>
 *         <li>500 - internal error</li>
 *         <li>400 - invalid parameters</li>
 *         <li>404 - not found</li>
 *         <li>409 - data conflict errors - eg item already defined</li>
 *     </ul></li>
 *     <li>Error Message Id - to uniquely identify the message</li>
 *     <li>Error Message Text - includes placeholder to allow additional values to be captured</li>
 *     <li>SystemAction - describes the result of the error</li>
 *     <li>UserAction - describes how a user should correct the error</li>
 * </ul>
 */
public enum OMFErrorCode implements ExceptionMessageSet
{
    /**
     * OPEN-METADATA-400-001 - The {0} survey action service has been disconnected - either due to its own actions or a cancel request
     */
    DISCONNECT_DETECTED(400, "OPEN-METADATA-400-001",
                        "The {0} survey action service has been disconnected - either due to its own actions or a cancel request",
                        "The survey action framework will attempt to stop the work of the survey action framework",
                        "Monitor the shutdown of the survey action service.",
                        "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-002 - The object passed on the {0} parameter of the {1} operation is null
     */
    NULL_OBJECT(400, "OPEN-METADATA-400-002",
                "The object passed on the {0} parameter of the {1} operation is null",
                "The system cannot process the request without this object.",
                "Correct the code in the caller to provide the object.",
                "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-003 - The connector received an unexpected IO exception when reading the file named {0}; the error message was: {1}
     */
    UNEXPECTED_IO_EXCEPTION(400, "OPEN-METADATA-400-003",
                            "The listener manager received an unexpected IO exception when reading the file named {0}; the error message was: {1}",
                            "The listener manager attempted to retrieve the canonical file name and an IO exception occurred.  It is therefore unable to monitor the file.",
                            "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                            "https://egeria-project.org/frameworks/omf/overview/"),
    
    /**
     * OPEN-METADATA-400-004 - The name passed on the {0} parameter of the {1} operation is null
     */
    NULL_NAME(400, "OPEN-METADATA-400-004",
              "The name passed on the {0} parameter of the {1} operation is null",
              "The system cannot process the request without a name.",
              "Correct the code in the caller to provide the name on the parameter.",
              "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-005 - The unique identifier (guid) passed on the {0} parameter of the {1} operation is null
     */
    NULL_GUID(400, "OPEN-METADATA-400-005",
              "The unique identifier (guid) passed on the {0} parameter of the {1} operation is null",
              "The system cannot process the request without a guid.",
              "Correct the code in the caller to provide the guid.",
              "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-009 - {0} cannot add a new element to location {1} of an array of size {2} value
     */
    ARRAY_OUT_OF_BOUNDS(400, "OPEN-METADATA-400-009",
                        "{0} cannot add a new element to location {1} of an array of size {2} value",
                        "There is an error in the update of an ArrayTypePropertyValue.",
                        "Recode the call to the property object with a valid element location and retry.",
                        "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-011 - The valid metadata value {0} for property {1} is not found
     */
    VALID_METADATA_MISSING(400, "OPEN-METADATA-400-011",
                           "The valid metadata value {0} for property {1} is not found",
                           "The metadata element for this valid metadata value is not stored in the repository.",
                           "Check the parameter of the call to make sure there name and value have been properly defined.",
                           "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-012 - The unique identifier (guid) passed on the {0} parameter of the {1} operation is null
     */
    INVALID_GUID(400, "OPEN-METADATA-400-012",
              "The unique identifier (guid) passed on the {0} parameter of the {1} operation contains invalid characters",
              "The system cannot process the request with this guid.",
              "Correct the code in the caller to provide the correct guid.  GUIDs are of this form '1a27f402-4638-4002-8e5c-74143661ebb4'.",
              "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-013 - The objects passed on the replacement attributes and placeholder properties of the {0} operation are both null; the template has no new values to map
     */
    NULL_TEMPLATE_INSERTS(400, "OPEN-METADATA-400-013",
                "The objects passed on the replacement attributes and placeholder properties of the {0} operation are both null; the template has no new values to map",
                "The system cannot process the request without some additional values.",
                "Correct the code in the caller to provide either replacement attributes and/or placeholder properties.",
                "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-020 - The user identifier (user id) passed on the {0} operation is null
     */
    NULL_USER_ID(400, "OPEN-METADATA-400-020",
                 "The user identifier (user id) passed on the {0} operation is null",
                 "The system cannot process the request without a user id.",
                 "Correct the code in the caller to provide the user id.",
                 "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-021 - The text field value passed on the {0} parameter of the {1} operation is null
     */
    NULL_TEXT(400, "OPEN-METADATA-400-021",
              "The text field value passed on the {0} parameter of the {1} operation is null",
              "The system cannot process the request without this text field value.",
              "Correct the code in the caller to provide a value in the text field.",
              "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-022 - The search string passed on the {0} parameter of the {1} operation is null
     */
    NULL_SEARCH_STRING(400, "OPEN-METADATA-400-022",
                       "The search string passed on the {0} parameter of the {1} operation is null",
                       "The system cannot process the request without a search string.",
                       "Correct the code in the caller to provide the search string.",
                       "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-023 - The starting point for the results {0}, passed on the {1} parameter of the {2} operation, is negative
     */
    NEGATIVE_START_FROM(400, "OPEN-METADATA-400-023",
                        "The starting point for the results {0}, passed on the {1} parameter of the {2} operation, is negative",
                        "The system cannot process the request with this invalid value.  It should be zero for the start of the values, or a number greater than 0 to start partway down the list",
                        "Correct the code in the caller to provide a non-negative value for the starting point.",
                        "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-024 - The page size {0} for the results, passed on the {1} parameter of the {2} operation, is negative
     */
    NEGATIVE_PAGE_SIZE(400, "OPEN-METADATA-400-024",
                       "The page size {0} for the results, passed on the {1} parameter of the {2} operation, is negative",
                       "The system cannot process the request with this invalid value.  It should be zero to return all the result, or greater than zero to set a maximum",
                       "Correct the code in the caller to provide a non-negative value for the page size.",
                       "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-025 - The number of records to return, {0}, passed on the {1} parameter of the {2} operation, is greater than the allowable maximum of {3}
     */
    MAX_PAGE_SIZE(400, "OPEN-METADATA-400-025",
                  "The number of records to return, {0}, passed on the {1} parameter of the {2} operation, is greater than the allowable maximum of {3}",
                  "The system cannot process the request with this page size value.",
                  "Correct the code in the caller to provide a smaller page size.",
                  "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-026 - The {0} element is of type {1} rather than the expected type of {2}
     */
    WRONG_TYPE_FOR_ELEMENT(400, "OPEN-METADATA-400-026",
                  "The {0} element is of type {1} rather than the expected type of {2}",
                  "The system has retrieved an element that is not of the same type as expected.  The expected type is either supplied by the caller in the 'metadataElementTypeName' requests body field or the service uses its default value.",
                  "Correct the code in the caller to provide a suitable type name, or use a different service.",
                  "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-027 - The {0} file passed on method {1} by connector {2} is not a directory
     */
    NOT_DIRECTORY(400, "OPEN-METADATA-400-027",
                           "The {0} file passed on method {1} by connector {2} is not a directory",
                           "The connector has passed a file rather than a directory when registering a file listener.",
                           "Correct the code in the connector to provide a suitable directory, or use a different service.",
                           "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-400-028 - The {0} properties supplied on the request include the following properties that are not supported by this type of properties object: {1}
     */
    UNRECOGNIZED_PROPERTIES(400, "OPEN-METADATA-400-028",
                            "The {0} properties supplied on the request include the following properties that are not supported by this type of properties object: {1}",
                            "The request is rejected because the unrecognized properties would be ignored, and the resulting metadata would not match the caller's intent.",
                            "Check the names of the listed properties.  They may be misspelt, or belong to a different type of properties object.  Correct the request and retry.  Alternatively, set strictPropertyValidation to false in the request options to have unrecognized properties ignored.",
                            "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-404-002 - Multiple {0} elements where found with a name of {1}: the identifiers of the returned elements are {2}; the calling method is {3}, the name parameter is {4} and the server is {5}
     */
    MULTIPLE_ENTITIES_FOUND(404, "OPEN-METADATA-404-002",
                            "Multiple {0} elements where found with the unique name of {1}: the identifiers of the returned elements are {2}; the calling method is {3}, the name parameter is {4} and the server is {5}",
                            "The system cannot process a request because multiple elements have been discovered and it is unsure which one to use.",
                            "Investigate why multiple elements exist.  Then retry the request once the issue is resolved.",
                            "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-404-008 - The element {0} passed in parameter {1} to the {2} operation is not known
     */
    UNKNOWN_ELEMENT(404, "OPEN-METADATA-404-008",
                    "The element {0} passed in parameter {1} to the {2} operation is not known",
                    "The system cannot complete the request because the element it needs is not in the metadata repository or is not visible to the caller.",
                    "Check the unique identifier of the element and that the caller is permitted to see it, then retry the request.",
                    "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-404-007 - The {0} connector can not retrieve the correlation information for {1} open metadata element {2} linked via metadata collection {3} to external element {4}
     */
    MISSING_CORRELATION(404, "OPEN-METADATA-404-007",
                        "The {0} connector can not retrieve the correlation information for {1} open metadata element {2} linked via metadata collection {3} to external element {4}",
                        "The correlation information that should be associated with the open metadata element is missing and the connector is not able to confidently synchronize it with the element from the external system.",
                        "Review the audit log to determine if there were errors detected when the open metadata entity was created.  The simplest resolution is to add the correlation information to the open metadata entity to allow the synchronization to continue.",
                        "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-001 - Unexpected {0} exception in service {1} detected by method {2}.  The error message was {3}
     */
    UNEXPECTED_EXCEPTION(500, "OPEN-METADATA-500-001",
                         "Unexpected {0} exception in service {1} detected by method {2}.  The error message was {3}",
                         "The named service failed during its operation.",
                         "This may be a configuration or a code error.  Look for other error messages and review the code of the governance action service. " +
                                 "Once the cause is resolved, retry the governance request.",
                                 "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-002 - The Java class {0} for PrimitiveTypeCategory {1} is not known
     */
    INVALID_PRIMITIVE_CLASS_NAME(500, "OPEN-METADATA-500-002",
                                 "The Java class {0} for PrimitiveTypeCategory {1} is not known",
                                 "There is an internal error in Java class PrimitiveTypeCategory as it has been set up with an invalid class.",
                                 "Raise a Github issue to get this fixed.",
                                 "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-003 - The primitive value should be stored in Java class {0} rather than {1} since it is of PrimitiveTypeCategory {2}
     */
    INVALID_PRIMITIVE_VALUE(500, "OPEN-METADATA-500-003",
                            "The primitive value should be stored in Java class {0} rather than {1} since it is of PrimitiveTypeCategory {2}",
                            "There is an internal error in the creation of a PrimitiveTypeValue.",
                            "Open an issue on GitHub to get this addressed.",
                            "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-004 - There is a problem in the definition of primitive type {0}
     */
    INVALID_PRIMITIVE_CATEGORY(500, "OPEN-METADATA-500-004",
                               "There is a problem in the definition of primitive type {0}",
                               "There is an internal error during the creation of a PrimitiveTypeValue.",
                               "Open a Github issue to get this looked into.",
                               "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-005 - The value supplied for an attribute of PrimitiveTypeCategory {0} is expected as Java class {1} but was supplied as Java class {2}
     */
    INVALID_PRIMITIVE_TYPE(500, "OPEN-METADATA-500-005",
                           "The value supplied for an attribute of PrimitiveTypeCategory {0} is expected as Java class {1} but was supplied as Java class {2}",
                           "There is an internal error - code that sets a primitive property value is using an incorrect Java class.",
                           "Report as a Github issue to get this addressed.",
                           "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-006 - An unsupported bean class named {0} was passed to the repository services by the {1} request for
     * open metadata access service {2} on server {3}; error message was: {4}
     */
    INVALID_BEAN_CLASS(500, "OPEN-METADATA-500-006",
                       "An unsupported bean class named {0} was passed to the repository services by the {1} request for open metadata access service {2} on " +
                               "server {3}; error message was: {4}",
                       "The system cannot process the request because it is not able to instantiate the bean.",
                       "Correct the code that initializes the converter during server start up.",
                       "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-007 - The {0} service has not implemented the {1} method in a subclass of the {2} converter class for
     * bean class {3} and so cannot create the bean for method {4}
     */
    MISSING_CONVERTER_METHOD(500, "OPEN-METADATA-500-007",
                             "The {0} service has not implemented the {1} method in a subclass of the {2} converter class for bean class {3} and so is " +
                                     "unable to create the bean for method {4}",
                             "The system cannot process the request because it is not able to populate the bean.",
                             "Correct the converter implementation as part of this module.",
                             "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-009 - One of the converters for the {0} service is not able to populate a bean of type {1}
     * because a metadata instance of type {2} has not passed to method {3}
     */
    MISSING_METADATA_INSTANCE(500, "OPEN-METADATA-500-009",
                              "One of the converters for the {0} service is not able to populate a bean of type {1} " +
                                      "because a metadata instance of type {2} has not passed to method {3}",
                              "The system cannot process the request because it is missing one or more metadata elements " +
                                      "needed to instantiate the bean.",
                              "Correct the handler code that calls the converter as part of this request since it has not passed sufficient" +
                                      " metadata instances to the converter.  Alternatively, these instances may not be in the repositories " +
                                      "(legitimately) and the converter needs to be able to handle that variation.",
                                      "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-011 - An entity has been retrieved by method {0} from service {1} that has an invalid header: {2}
     */
    BAD_ENTITY(500, "OPEN-METADATA-500-011",
               "An entity has been retrieved by method {0} from service {1} that has an invalid header: {2}",
               "The system cannot format all or part of the response because the repositories have returned an invalid entity.",
               "Use knowledge of the request and the contents of the repositories to track down and correct the invalid entity.  " +
                       "There is probably an error in the implementation of the repository that originated the entity.",
                       "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-013 - A relationship has been retrieved by method {0} from service {1} that has an invalid header: {2}
     */
    BAD_RELATIONSHIP(500, "OPEN-METADATA-500-013",
                     "A relationship has been retrieved by method {0} from service {1} that has an invalid header: {2}",
                     "The system cannot format all or part of the response because the repositories have returned an invalid relationship.",
                     "Use knowledge of the request and the contents of the repositories to track down and correct the invalid relationship.  " +
                             "There is probably an error in the implementation of the repository that originated the relationship.",
                             "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-500-025 - The Design Model OMAS has received an unexpected {0} exception while formatting a response during method {1}.  The message was: {2}
     */
    UNEXPECTED_CONVERTER_EXCEPTION(500, "OPEN-METADATA-500-025",
                                   "The Open Metadata Store has received an unexpected {0} exception while formatting a response during method {1} for service {2}.  The message was: {3}",
                                   "The request returns with this exception to indicate there has been an internal server error. The server also created a detailed error message and stack trace in the audit log.",
                                   "Review the stack trace to identify where the error occurred and work to resolve the cause.",
                                   "https://egeria-project.org/frameworks/omf/overview/"),

    /**
     * OPEN-METADATA-503-002 - A caller {0} has passed an invalid parameter to the property helper {1} operation as part of the {2}
     * request resulting in an unexpected exception {3} with message {4}
     */
    HELPER_LOGIC_EXCEPTION(503, "OPEN-METADATA-503-002",
                           "A caller {0} has passed an invalid parameter to the property helper {1} operation as part of the {2} request resulting in an " +
                                   "unexpected {3} exception with message {4}",
                           "The open metadata component has invoked the property helper operations in the wrong sequence or has a similar logic error.",
                           "Review the code around the original exception to detect the source of the error.",
                           "https://egeria-project.org/frameworks/omf/overview/"),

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
     * @param errorMessageId   unique Id for the message
     * @param errorMessage   text for the message
     * @param systemAction   description of the action taken by the system when the error condition happened
     * @param userAction   instructions for resolving the error
     */
    OMFErrorCode(int httpErrorCode, String errorMessageId, String errorMessage, String systemAction, String userAction)
    {
        this(httpErrorCode, errorMessageId, errorMessage, systemAction, userAction, null);
    }


    /**
     * The constructor expects to be passed one of the enumeration rows defined above.
     *
     * @param httpErrorCode   error code to use over REST calls
     * @param errorMessageId   unique Id for the message
     * @param errorMessage   text for the message
     * @param systemAction   description of the action taken by the system when the error condition happened
     * @param userAction   instructions for resolving the error
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    OMFErrorCode(int httpErrorCode, String errorMessageId, String errorMessage, String systemAction, String userAction, String url)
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
        return "OMFErrorCode{" +
                       "httpErrorCode=" + httpErrorCode +
                       ", errorMessageId='" + errorMessageId + '\'' +
                       ", errorMessage='" + errorMessage + '\'' +
                       ", systemAction='" + systemAction + '\'' +
                       ", userAction='" + userAction + '\'' +
                       ", url='" + url + '\'' +
                       '}';
    }
}
