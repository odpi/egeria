/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.TermAssignmentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.StewardshipManagementHandler;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.MetadataRelationshipSummary;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.MetadataRelationshipSummaryList;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SupplementaryPropertiesProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.AssignmentScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.RunMetricsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SealedProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.DerivedDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SupersededProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.MoreInformationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.ResourceListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AccountingCodesProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.SecurityTagsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ZoneMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;
import java.util.Map;
import org.odpi.openmetadata.frameworks.openmetadata.properties.IncompleteProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.MemberPopularityProfileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.UsageActivityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.PromiseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.ObjectIdentifierProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.referencedata.ReferenceDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.MobileResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.InstanceMetadataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.MetamodelInstanceProperties;

/**
 * Provides services for connectors to work with lineage relationships.
 */
public class ClassificationExplorerClient extends ConnectorContextClientBase
{
    private final StewardshipManagementHandler stewardshipManagementHandler;


    /**
     * Constructor for connector context client.
     *
     * @param parentContext connector's context
     * @param localServerName local server where this client is running - used for error handling
     * @param localServiceName local service that his connector is hosted by - used for error handling
     * @param connectorUserId the userId to use with all requests for open metadata
     * @param connectorGUID the unique identifier that represents this connector in open metadata
     * @param externalSourceGUID unique identifier of the software server capability for the source of metadata
     * @param externalSourceName unique name of the software server capability for the source of metadata
     * @param openMetadataClient client to access the open metadata store
     * @param auditLog logging destination
     * @param maxPageSize max number of elements that can be returned on a query
     */
    public ClassificationExplorerClient(ConnectorContextBase     parentContext,
                                        String                   localServerName,
                                        String                   localServiceName,
                                        String                   connectorUserId,
                                        String                   connectorGUID,
                                        String                   externalSourceGUID,
                                        String                   externalSourceName,
                                        OpenMetadataClient       openMetadataClient,
                                        AuditLog                 auditLog,
                                        int                      maxPageSize)
    {
        super(parentContext, localServerName, localServiceName, connectorUserId, connectorGUID, externalSourceGUID, externalSourceName, auditLog, maxPageSize);

        this.stewardshipManagementHandler = new StewardshipManagementHandler(localServerName, auditLog, localServiceName, openMetadataClient);
    }


    /**
     * Copy/clone constructor.
     *
     * @param template client to copy
     * @param specificTypeName type name override
     */
    public ClassificationExplorerClient(ClassificationExplorerClient template,
                                        String      specificTypeName)
    {
        super(template);

        this.stewardshipManagementHandler = new StewardshipManagementHandler(template.stewardshipManagementHandler, specificTypeName);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRootElement getRootElementByUniqueName(String     uniqueName,
                                                              String     uniquePropertyName,
                                                              GetOptions getOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        return stewardshipManagementHandler.getRootElementByUniqueName(connectorUserId, uniqueName, uniquePropertyName, getOptions);
    }


    /**
     * Retrieve elements of the requested type name.
     *
     * @param queryOptions details of the search
     *
     * @return list of element summaries
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getRootElementsByType(QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        return stewardshipManagementHandler.getRootElementsByType(connectorUserId, queryOptions);
    }


    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param guid unique name for the metadata element
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException unable to access the element
     * @throws PropertyServerException  problem accessing the metadata store
     */
    public OpenMetadataRootElement getRootElementByGUID(String     guid,
                                                        GetOptions getOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        final String methodName = "getRootElementByGUID";

        return stewardshipManagementHandler.getRootElementByGUID(connectorUserId, guid, getOptions, methodName);
    }


    /**
     * Retrieve metadata elements based on the search string.
     *
     * @param searchString  string to search for in the properties - null returns all elements of the type
     *                      set in the client.
     * @param searchOptions multiple options to control the query
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException  the unique identifier is null.
     * @throws UserNotAuthorizedException unable to access the element
     * @throws PropertyServerException    problem accessing the metadata store
     */
    public List<OpenMetadataRootElement> findRootElements(String searchString,
                                                          SearchOptions searchOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        final String methodName = "findRootElements";

        return stewardshipManagementHandler.findRootElements(connectorUserId, searchString, searchOptions, methodName);
    }


    /**
     * Retrieve the authored elements that match the search string and optional content status.
     *
     * @param searchString string to search for
     * @param contentStatusList   optional status list
     * @param searchOptions   multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findAuthoredElements(String              searchString,
                                                              List<ContentStatus> contentStatusList,
                                                              SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        return stewardshipManagementHandler.findAuthoredElements(connectorUserId, searchString, contentStatusList, searchOptions);
    }


    /**
     * Retrieve the elements that match the category name and status.
     *
     * @param category   type to search for
     * @param contentStatusList optional status list
     * @param suppliedQueryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getAuthoredElementsByCategory(String              category,
                                                                       List<ContentStatus> contentStatusList,
                                                                       QueryOptions        suppliedQueryOptions) throws InvalidParameterException,
                                                                                                                        PropertyServerException,
                                                                                                                        UserNotAuthorizedException
    {
        return stewardshipManagementHandler.getAuthoredElementsByCategory(connectorUserId, category, contentStatusList, suppliedQueryOptions);
    }


    /**
     * Returns the list of elements of the appropriate type with a particular name.
     * Caller responsible for mermaid graph.
     *
     * @param name                     name of the element to return - match is full text match in qualifiedName or name
     * @param propertyNames            list of property names to consider
     * @param queryOptions             multiple options to control the query
     * @param methodName               calling method
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getRootElementsByName(String       name,
                                                               List<String> propertyNames,
                                                               QueryOptions queryOptions,
                                                               String       methodName) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        return stewardshipManagementHandler.getRootElementsByName(connectorUserId, name, propertyNames, queryOptions, methodName);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions options to control the retrieve
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRootElement getLineageElementByUniqueName(String     uniqueName,
                                                                 String     uniquePropertyName,
                                                                 GetOptions getOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        return stewardshipManagementHandler.getLineageElementByUniqueName(connectorUserId, uniqueName, uniquePropertyName, getOptions);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name) and the DELETED status.
     * This method assumes all effective dates, and forLineage and forDuplicateProcessing are false,
     * to cast the widest net.
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions options to control the retrieve
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRootElement getDeletedElementByUniqueName(String     uniqueName,
                                                                 String     uniquePropertyName,
                                                                 GetOptions getOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        return stewardshipManagementHandler.getDeletedElementByUniqueName(connectorUserId, uniqueName, uniquePropertyName, getOptions);
    }


    /**
     * Returns the list of elements of the appropriate type with a particular name.
     * Caller responsible for mermaid graph.
     *
     * @param elementGUID unique identifier for the starting metadata element
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param queryOptions            multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getRelatedRootElements(String       elementGUID,
                                                                int          startingAtEnd,
                                                                String       relationshipTypeName,
                                                                QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        final String methodName = "getRelatedRootElements";
        final String guidPropertyName = "elementGUID";

        return stewardshipManagementHandler.getRelatedRootElements(connectorUserId, elementGUID, guidPropertyName, startingAtEnd, relationshipTypeName, OpenMetadataType.OPEN_METADATA_ROOT.typeName, queryOptions, methodName);
    }


    /**
     * Retrieve relationships of the requested relationship type name.
     *
     * @param relationshipTypeName name of relationship
     * @param queryOptions search options
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<MetadataRelationshipSummary> getRelationshipsByType(String         relationshipTypeName,
                                                                    QueryOptions   queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        return stewardshipManagementHandler.getRelationships(connectorUserId, relationshipTypeName, queryOptions);
    }


    /**
     * Retrieve the relationship using its unique identifier.
     *
     * @param relationshipGUID unique identifier for the relationship
     * @param getOptions multiple options to control the query
     *
     * @return relationship properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public  MetadataRelationshipSummary getRelationshipSummaryByGUID(String     relationshipGUID,
                                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        return stewardshipManagementHandler.getRelationshipSummaryByGUID(connectorUserId, relationshipGUID, getOptions);
    }


    /**
     * Retrieve elements with the requested classification name and with the requested a value found in
     * one of the classification's properties specified.  The value must be contained in the
     * properties rather than needing to be an exact match.
     * An open metadata type name may be supplied to restrict the results.
     *
     * @param classificationName name of classification
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param searchOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findElementsByClassificationWithPropertyValue(String        classificationName,
                                                                                       String        propertyValue,
                                                                                       List<String>  propertyNames,
                                                                                       SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        return stewardshipManagementHandler.findElementsByClassificationWithPropertyValue(connectorUserId, classificationName, propertyValue, propertyNames, searchOptions);
    }


    /**
     * Return information about the elements classified with the confidence classification.
     *
     * @param returnSpecificLevel should the results be filtered by levelIdentifier?
     * @param levelIdentifier the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getConfidenceClassifiedElements(boolean             returnSpecificLevel,
                                                                         int                 levelIdentifier,
                                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        return stewardshipManagementHandler.getConfidenceClassifiedElements(connectorUserId, returnSpecificLevel, levelIdentifier, queryOptions);
    }


    /**
     * Return information about the elements classified with the impact classification.
     *
     * @param returnSpecificLevel should the results be filtered by levelIdentifier?
     * @param levelIdentifier the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getImpactClassifiedElements(boolean             returnSpecificLevel,
                                                                     int                 levelIdentifier,
                                                                     QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                              UserNotAuthorizedException,
                                                                                                              PropertyServerException
    {
        return stewardshipManagementHandler.getImpactClassifiedElements(connectorUserId, returnSpecificLevel, levelIdentifier, queryOptions);
    }


    /**
     * Return information about the elements classified with the criticality classification.
     *
     * @param returnSpecificLevel should the results be filtered by levelIdentifier?
     * @param levelIdentifier the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getCriticalityClassifiedElements(boolean             returnSpecificLevel,
                                                                          int                 levelIdentifier,
                                                                          QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                   UserNotAuthorizedException,
                                                                                                                   PropertyServerException
    {
        return stewardshipManagementHandler.getCriticalityClassifiedElements(connectorUserId, returnSpecificLevel, levelIdentifier, queryOptions);
    }


    /**
     * Return information about the elements classified with the confidentiality classification.
     *
     * @param returnSpecificLevel should the results be filtered by levelIdentifier?
     * @param levelIdentifier the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getConfidentialityClassifiedElements(boolean             returnSpecificLevel,
                                                                              int                 levelIdentifier,
                                                                              QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException
    {
        return stewardshipManagementHandler.getConfidentialityClassifiedElements(connectorUserId, returnSpecificLevel, levelIdentifier, queryOptions);
    }


    /**
     * Return information about the elements classified with the retention classification.
     *
     * @param returnSpecificLevel should the results be filtered by levelIdentifier?
     * @param levelIdentifier the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getRetentionClassifiedElements(boolean             returnSpecificLevel,
                                                                        int                 levelIdentifier,
                                                                        QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 PropertyServerException
    {
        return stewardshipManagementHandler.getRetentionClassifiedElements(connectorUserId, returnSpecificLevel, levelIdentifier, queryOptions);
    }


    /**
     * Return information about the contents of a subject area such as the glossaries, reference data sets and quality definitions.
     *
     * @param securityLabels       description of the query
     * @param securityProperties    description of the query
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getSecurityTaggedElements(List<String>              securityLabels,
                                                                   Map<String, Object>       securityProperties,
                                                                   QueryOptions              queryOptions) throws InvalidParameterException,
                                                                                                                  UserNotAuthorizedException,
                                                                                                                  PropertyServerException
    {
        return stewardshipManagementHandler.getSecurityTaggedElements(connectorUserId, securityLabels, securityProperties, queryOptions);
    }


    /**
     * Return information about the contents of a subject area such as the glossaries, reference data sets and quality definitions.
     *
     * @param owner unique identifier for the owner
     * @param queryOptions multiple options to control the query
     *
     * @return list of element summaries
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getOwnersElements(String       owner,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return stewardshipManagementHandler.getOwnersElements(connectorUserId, owner, queryOptions);
    }


    /**
     * Return information about the elements from a specific origin.
     *
     * @param properties values to search on - null means any value
     * @param queryOptions multiple options to control the query
     *
     * @return list of the elements from the origin
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getElementsByOrigin(DigitalResourceOriginProperties properties,
                                                             QueryOptions                    queryOptions) throws InvalidParameterException,
                                                                                                                  UserNotAuthorizedException,
                                                                                                                  PropertyServerException

    {
        return stewardshipManagementHandler.getElementsByOrigin(connectorUserId, properties, queryOptions);
    }


    /**
     * Retrieve the glossary terms linked via a "SemanticAssignment" relationship to the requested element.
     *
     * @param elementGUID unique identifier of the element
     * @param expression       Optional relationship property  to match
     * @param description       Optional relationship property  to match
     * @param status       Optional relationship property  to match
     * @param returnSpecificConfidence  should it match on the confidence value
     * @param confidence       Optional relationship property  to match
     * @param createdBy       Optional relationship property  to match
     * @param steward       Optional relationship property  to match
     * @param source       Optional relationship property  to match
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getMeanings(String               elementGUID,
                                                     String               expression,
                                                     String               description,
                                                     TermAssignmentStatus status,
                                                     boolean              returnSpecificConfidence,
                                                     int                  confidence,
                                                     String               createdBy,
                                                     String               steward,
                                                     String               source,
                                                     QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException

    {
        return stewardshipManagementHandler.getMeanings(connectorUserId,
                                                        elementGUID,
                                                        expression,
                                                        description,
                                                        status,
                                                        returnSpecificConfidence,
                                                        confidence,
                                                        createdBy,
                                                        steward,
                                                        source,
                                                        queryOptions);
    }


    /**
     * Retrieve the elements linked via a "SemanticAssignment" relationship to the requested glossary term.
     *
     * @param glossaryTermGUID unique identifier of the glossary term that the returned elements are linked to
     * @param expression       Optional relationship property  to match
     * @param description       Optional relationship property  to match
     * @param status       Optional relationship property  to match
     * @param returnSpecificConfidence  should it match on the confidence value
     * @param confidence       Optional relationship property  to match
     * @param createdBy       Optional relationship property  to match
     * @param steward       Optional relationship property  to match
     * @param source       Optional relationship property  to match
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getSemanticAssignees(String               glossaryTermGUID,
                                                              String               expression,
                                                              String               description,
                                                              TermAssignmentStatus status,
                                                              boolean              returnSpecificConfidence,
                                                              int                  confidence,
                                                              String               createdBy,
                                                              String               steward,
                                                              String               source,
                                                              QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException

    {
        return stewardshipManagementHandler.getSemanticAssignees(connectorUserId, glossaryTermGUID, expression, description, status, returnSpecificConfidence, confidence, createdBy, steward, source, queryOptions);
    }


    /**
     * Retrieve the governance definitions linked via a "GovernedBy" relationship to the requested element.
     *
     * @param elementGUID unique identifier of the element
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getGovernedByDefinitions(String       elementGUID,
                                                                  QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException

    {
        return stewardshipManagementHandler.getGovernedByDefinitions(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "GovernedBy" relationship to the requested governance definition.
     *
     * @param governanceDefinitionGUID unique identifier of the governance definition that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getGovernedElements(String       governanceDefinitionGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException

    {
        return stewardshipManagementHandler.getGovernedElements(connectorUserId, governanceDefinitionGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "SourceFrom" relationship to the requested element.
     * The elements returned were used to create the requested element.  Typically only one element is returned.
     *
     * @param elementGUID unique identifier of the element
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getSourceElements(String       elementGUID,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException

    {
        return stewardshipManagementHandler.getSourceElements(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "SourceFrom" relationship to the requested element.
     * The elements returned were created using the requested element as a template.
     *
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getElementsSourcedFrom(String       elementGUID,
                                                                QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException

    {
        return stewardshipManagementHandler.getElementsSourcedFrom(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "ScopedBy" relationship to the requested element.
     *
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getScopes(String       elementGUID,
                                                   QueryOptions queryOptions) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException

    {
        return stewardshipManagementHandler.getScopes(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "ScopedBy" relationship to the requested scope.
     *
     * @param scopeGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getScopedElements(String       scopeGUID,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException

    {
        return stewardshipManagementHandler.getCertifiedElements(connectorUserId, scopeGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "ResourceList" relationship to the requested element.
     *
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getResourceList(String       elementGUID,
                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException

    {
        return stewardshipManagementHandler.getResourceList(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "ResourceList" relationship to the requested resource.
     *
     * @param resourceGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getSupportedByResource(String       resourceGUID,
                                                                QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException

    {
        return stewardshipManagementHandler.getSupportedByResource(connectorUserId, resourceGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "License" relationship to the requested LicenseType.
     *
     * @param licenseTypeGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getLicensedElements(String       licenseTypeGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        return stewardshipManagementHandler.getLicensedElements(connectorUserId, licenseTypeGUID, queryOptions);
    }


    /**
     * Retrieve the LicenseTypes linked via a "License" relationship to the requested element.
     *
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getLicenses(String       elementGUID,
                                                     QueryOptions queryOptions) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        return stewardshipManagementHandler.getLicenses(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve the elements linked via a "Certification" relationship to the requested CertificationType.
     *
     * @param certificationTypeGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getCertifiedElements(String       certificationTypeGUID,
                                                              QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return stewardshipManagementHandler.getCertifiedElements(connectorUserId, certificationTypeGUID, queryOptions);
    }


    /**
     * Retrieve the CertificationTypes linked via a "Certification" relationship to the requested element.
     *
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getCertifications(String       elementGUID,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return stewardshipManagementHandler.getCertifications(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve elements linked via the requested relationship type name and with the requested value
     * found in one of the relationship's properties specified.  The value must match exactly.
     * An open metadata type name may be supplied to restrict the types of elements returned.
     *
     * @param elementGUID unique identifier of the starting element
     * @param relationshipTypeName name of relationship
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getRelatedElements(String              elementGUID,
                                                            String              relationshipTypeName,
                                                            int                 startingAtEnd,
                                                            String              propertyValue,
                                                            List<String>        propertyNames,
                                                            QueryOptions        queryOptions,
                                                            String              methodName) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        return stewardshipManagementHandler.getRelatedElements(connectorUserId, elementGUID, relationshipTypeName, startingAtEnd, propertyValue, propertyNames, queryOptions, methodName);
    }


    /**
     * Retrieve elements linked via the requested relationship type name and with the relationship's properties
     * specified.  The value must be contained in one of the properties specified (or any property if no property names are specified).
     * An open metadata type name may be supplied to restrict the linked elements that are matched.
     *
     * @param elementGUID unique identifier of the starting element
     * @param relationshipTypeName name of relationship
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param searchOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findRelatedElementsWithPropertyValue(String              elementGUID,
                                                                              String              relationshipTypeName,
                                                                              int                 startingAtEnd,
                                                                              String              propertyValue,
                                                                              List<String>        propertyNames,
                                                                              SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        return stewardshipManagementHandler.findRelatedElementsWithPropertyValue(connectorUserId, elementGUID, relationshipTypeName, startingAtEnd, propertyValue, propertyNames, searchOptions);
    }


    /**
     * Retrieve relationships of the requested relationship type name and with the requested a value found in
     * one of the relationship's properties specified.  The value must match exactly.
     *
     * @param relationshipTypeName name of relationship
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param queryOptions multiple options to control the query
     * @param methodName  calling method
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public MetadataRelationshipSummaryList getRelationships(String              relationshipTypeName,
                                                            String              propertyValue,
                                                            List<String>        propertyNames,
                                                            QueryOptions        queryOptions,
                                                            String              methodName) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        return stewardshipManagementHandler.getRelationships(connectorUserId, relationshipTypeName, propertyValue, propertyNames, queryOptions, methodName);
    }


    /**
     * Retrieve relationships of the requested relationship type name and with the requested a value found in one of
     * the relationship's properties specified.  The value must only be contained in the properties rather than
     * needing to be an exact match.
     *
     * @param relationshipTypeName name of relationship
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param searchOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public MetadataRelationshipSummaryList findRelationshipsWithPropertyValue(String              relationshipTypeName,
                                                                              String              propertyValue,
                                                                              List<String>        propertyNames,
                                                                              SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        return stewardshipManagementHandler.findRelationshipsWithPropertyValue(connectorUserId,
                                                                               relationshipTypeName,
                                                                               propertyValue,
                                                                               propertyNames,
                                                                               searchOptions);
    }


    /**
     * Classify the element (typically a context event, to do or incident report) to indicate the
     * level of impact to the organization that his event is likely to have.
     * The level of impact is expressed by the
     * levelIdentifier property.
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setImpactClassification(String                elementGUID,
                                        ImpactProperties      properties,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        stewardshipManagementHandler.setImpactClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the impact classification from the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearImpactClassification(String                elementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        stewardshipManagementHandler.clearImpactClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify the element (typically an asset) to indicate the level of confidence that the organization
     * has that the data is complete, accurate and up-to-date.  The level of confidence is expressed by the
     * levelIdentifier property.
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setConfidenceClassification(String                elementGUID,
                                            ConfidenceProperties  properties,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        stewardshipManagementHandler.setConfidenceClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the confidence classification from the element.  This normally occurs when the organization has lost track of the level of
     * confidence to assign to the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearConfidenceClassification(String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.clearConfidenceClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify the element (typically an asset) to indicate how critical the element (or associated resource)
     * is to the organization.  The level of criticality is expressed by the levelIdentifier property.
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the classification
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setCriticalityClassification(String                elementGUID,
                                             CriticalityProperties properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                              UserNotAuthorizedException,
                                                                                                              PropertyServerException
    {
        stewardshipManagementHandler.setCriticalityClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the criticality classification from the element.  This normally occurs when the organization has lost track of the level of
     * criticality to assign to the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearCriticalityClassification(String                 elementGUID,
                                               MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        stewardshipManagementHandler.clearCriticalityClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify the element (typically a data field, schema attribute or glossary term) to indicate the level of confidentiality
     * that any data associated with the element should be given.  If the classification is attached to a glossary term, the level
     * of confidentiality is a suggestion for any element linked to the glossary term via the SemanticAssignment classification.
     * The level of confidence is expressed by the levelIdentifier property.
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the classification
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setConfidentialityClassification(String                    elementGUID,
                                                 ConfidentialityProperties properties,
                                                 MetadataSourceOptions     metadataSourceOptions) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.setConfidentialityClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the confidence classification from the element.  This normally occurs when the organization has lost track of the level of
     * confidentiality to assign to the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearConfidentialityClassification(String                elementGUID,
                                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        stewardshipManagementHandler.clearConfidentialityClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify the element (typically an asset) to indicate how long the element (or associated resource)
     * is to be retained by the organization.  The policy to apply to the element/resource is captured by the retentionBasis
     * property.  The dates after which the element/resource is archived and then deleted are specified in the archiveAfter and deleteAfter
     * properties respectively.
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the classification
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setRetentionClassification(String                elementGUID,
                                           RetentionProperties   properties,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        stewardshipManagementHandler.setRetentionClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the retention classification from the element.  This normally occurs when the organization has lost track of, or no longer needs to
     * track the retention period to assign to the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearRetentionClassification(String                elementGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.clearRetentionClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the governance expectations classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the ownership
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addGovernanceExpectations(String                           elementGUID,
                                           GovernanceExpectationsProperties properties,
                                           MetadataSourceOptions            metadataSourceOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        stewardshipManagementHandler.addGovernanceExpectations(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the governance expectations classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the ownership
     * @param updateOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateGovernanceExpectations(String                           elementGUID,
                                             GovernanceExpectationsProperties properties,
                                             UpdateOptions                    updateOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        stewardshipManagementHandler.updateGovernanceExpectations(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the governance expectations classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearGovernanceExpectations(String                elementGUID,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        stewardshipManagementHandler.clearGovernanceExpectations(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the governance measurements classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addGovernanceMeasurements(String                           elementGUID,
                                           GovernanceMeasurementsProperties properties,
                                           MetadataSourceOptions            metadataSourceOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        stewardshipManagementHandler.addGovernanceMeasurements(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the governance measurements classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateGovernanceMeasurements(String                           elementGUID,
                                             GovernanceMeasurementsProperties properties,
                                             UpdateOptions                    updateOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        stewardshipManagementHandler.updateGovernanceMeasurements(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the governance measurements classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearGovernanceMeasurements(String                elementGUID,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        stewardshipManagementHandler.clearGovernanceMeasurements(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the data scope classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addDataScopeClassification(String                elementGUID,
                                            DataScopeProperties   properties,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        stewardshipManagementHandler.addDataScopeClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the data scope classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateDataScopeClassification(String              elementGUID,
                                              DataScopeProperties properties,
                                              UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        stewardshipManagementHandler.updateDataScopeClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the data scope classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearDataScopeClassification(String                elementGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.clearDataScopeClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the superseded classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties why the element is superseded and what replaced it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addSupersededClassification(String                elementGUID,
                                             SupersededProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.addSupersededClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the superseded classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties why the element is superseded and what replaced it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateSupersededClassification(String              elementGUID,
                                               SupersededProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.updateSupersededClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the superseded classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearSupersededClassification(String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.clearSupersededClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the derived data classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties whether the content can be produced again, its recipe process, the state of the inputs and the cost hint
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addDerivedDataClassification(String                elementGUID,
                                             DerivedDataProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.addDerivedDataClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the derived data classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties whether the content can be produced again, its recipe process, the state of the inputs and the cost hint
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateDerivedDataClassification(String              elementGUID,
                                               DerivedDataProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.updateDerivedDataClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the derived data classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearDerivedDataClassification(String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.clearDerivedDataClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the sealed classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties when the content was sealed, where its manifest is and what the last verification found
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addSealedClassification(String                elementGUID,
                                             SealedProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.addSealedClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the sealed classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties when the content was sealed, where its manifest is and what the last verification found
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateSealedClassification(String              elementGUID,
                                               SealedProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.updateSealedClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the sealed classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearSealedClassification(String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.clearSealedClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the content relevance classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties the relevance class, the basis for it and the confidence in it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addContentRelevanceClassification(String                elementGUID,
                                             ContentRelevanceProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.addContentRelevanceClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the content relevance classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties the relevance class, the basis for it and the confidence in it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateContentRelevanceClassification(String              elementGUID,
                                               ContentRelevanceProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.updateContentRelevanceClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the content relevance classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearContentRelevanceClassification(String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.clearContentRelevanceClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify a process to record statistics about its runs.
     *
     * @param elementGUID unique identifier of the process
     * @param properties details of the run metrics
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void  addRunMetricsClassification(String                elementGUID,
                                             RunMetricsProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.addRunMetricsClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the run metrics of a process.
     *
     * @param elementGUID unique identifier of the process
     * @param properties details of the run metrics
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void updateRunMetricsClassification(String               elementGUID,
                                               RunMetricsProperties properties,
                                               UpdateOptions        updateOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        stewardshipManagementHandler.updateRunMetricsClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the run metrics from a process.
     *
     * @param elementGUID unique identifier of the process
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void clearRunMetricsClassification(String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.clearRunMetricsClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify an anchor element (typically an asset or digital product) to record the usage activity around it and its anchored elements.
     *
     * @param elementGUID unique identifier of the element
     * @param properties details of the usage activity counts
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void  addUsageActivityClassification(String                  elementGUID,
                                                UsageActivityProperties properties,
                                                MetadataSourceOptions   metadataSourceOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        stewardshipManagementHandler.addUsageActivityClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the usage activity counts of an anchor element.
     *
     * @param elementGUID unique identifier of the element
     * @param properties details of the usage activity counts
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void updateUsageActivityClassification(String                  elementGUID,
                                                  UsageActivityProperties properties,
                                                  UpdateOptions           updateOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        stewardshipManagementHandler.updateUsageActivityClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the usage activity counts from an anchor element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void clearUsageActivityClassification(String                  elementGUID,
                                                 MetadataSourceOptions   metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        stewardshipManagementHandler.clearUsageActivityClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Classify an element to summarize the usage activity around its members.
     *
     * @param elementGUID unique identifier of the element
     * @param properties details of the member popularity profile
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void  addMemberPopularityProfileClassification(String                            elementGUID,
                                                          MemberPopularityProfileProperties properties,
                                                          MetadataSourceOptions             metadataSourceOptions) throws InvalidParameterException,
                                                                                                                          UserNotAuthorizedException,
                                                                                                                          PropertyServerException
    {
        stewardshipManagementHandler.addMemberPopularityProfileClassification(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Update the member popularity profile of an element.
     *
     * @param elementGUID unique identifier of the element
     * @param properties details of the member popularity profile
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void updateMemberPopularityProfileClassification(String                            elementGUID,
                                                            MemberPopularityProfileProperties properties,
                                                            UpdateOptions                     updateOptions) throws InvalidParameterException,
                                                                                                                    UserNotAuthorizedException,
                                                                                                                    PropertyServerException
    {
        stewardshipManagementHandler.updateMemberPopularityProfileClassification(connectorUserId, elementGUID, properties, updateOptions);
    }


    /**
     * Remove the member popularity profile from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void clearMemberPopularityProfileClassification(String                            elementGUID,
                                                           MetadataSourceOptions             metadataSourceOptions) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        stewardshipManagementHandler.clearMemberPopularityProfileClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }



    /**
     * Add the security tags for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the security tags
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addSecurityTags(String                 elementGUID,
                                 SecurityTagsProperties properties,
                                 MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        stewardshipManagementHandler.addSecurityTags(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the security tags classification from an element.
     *
     * @param elementGUID element where the security tags need to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearSecurityTags(String                elementGUID,
                                  MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        stewardshipManagementHandler.clearSecurityTags(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the accounting codes for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the accounting codes
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addAccountingCodes(String                     elementGUID,
                                    AccountingCodesProperties properties,
                                    MetadataSourceOptions      metadataSourceOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        stewardshipManagementHandler.addAccountingCodes(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the accounting codes classification from an element.
     *
     * @param elementGUID element where the accounting codes need to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearAccountingCodes(String                elementGUID,
                                     MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.clearAccountingCodes(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the ownership classification for an element.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the ownership
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addOwnership(String                elementGUID,
                              OwnershipProperties   properties,
                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.addOwnership(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the ownership classification from an element.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearOwnership(String                elementGUID,
                               MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        stewardshipManagementHandler.clearOwnership(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Add the origin classification for a digital resource.
     *
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the origin
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addDigitalResourceOrigin(String                          elementGUID,
                                         DigitalResourceOriginProperties properties,
                                         MetadataSourceOptions           metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        stewardshipManagementHandler.addDigitalResourceOrigin(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the origin classification from a digital resource.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearDigitalResourceOrigin(String                elementGUID,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        stewardshipManagementHandler.clearDigitalResourceOrigin(connectorUserId, elementGUID, metadataSourceOptions);
    }



    /**
     * Add the ZoneMembership classification for an element.
     *
     * @param elementGUID element to link it to
     * @param properties details of the origin
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addZoneMembership(String                   elementGUID,
                                  ZoneMembershipProperties properties,
                                  MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.addZoneMembership(connectorUserId, elementGUID, properties, metadataSourceOptions);
    }


    /**
     * Remove the ZoneMembership classification from a digital resource.
     *
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearZoneMembership(String                elementGUID,
                                    MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        stewardshipManagementHandler.clearZoneMembership(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Create a semantic assignment relationship between a glossary term and an element (normally a schema attribute, data field or asset).
     * This relationship indicates that the data associated with the element meaning matches the description in the glossary term.
     *
     * @param elementGUID unique identifier of the element that is being assigned to the glossary term
     * @param glossaryTermGUID unique identifier of the glossary term that provides the meaning
     * @param properties properties for the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setupSemanticAssignment(String                       elementGUID,
                                        String                       glossaryTermGUID,
                                        SemanticAssignmentProperties properties,
                                        MakeAnchorOptions            makeAnchorOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        stewardshipManagementHandler.setupSemanticAssignment(connectorUserId, elementGUID, glossaryTermGUID, properties, makeAnchorOptions);
    }


    /**
     * Remove a semantic assignment relationship between an element and its glossary term.
     *
     * @param elementGUID unique identifier of the element that is being assigned to the glossary term
     * @param glossaryTermGUID unique identifier of the glossary term that provides the meaning
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearSemanticAssignment(String        elementGUID,
                                        String        glossaryTermGUID,
                                        DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        stewardshipManagementHandler.clearSemanticAssignment(connectorUserId, elementGUID, glossaryTermGUID, deleteOptions);
    }


    /**
     * Link a scope to an element using the ScopedBy relationship.
     *
     * @param elementGUID unique identifier of the metadata element to link
     * @param scopeGUID identifier of the scoping deginiton to link
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addScopeToElement(String             elementGUID,
                                  String             scopeGUID,
                                  MakeAnchorOptions  makeAnchorOptions,
                                  ScopedByProperties properties) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        stewardshipManagementHandler.addScopeToElement(connectorUserId, elementGUID, scopeGUID, makeAnchorOptions, properties);
    }


    /**
     * Remove the ScopedBy relationship between two elements.
     *
     * @param elementGUID unique identifier of the metadata element to update
     * @param scopeGUID identifier of the scoping definition to unlink
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeScopeFromElement(String        elementGUID,
                                       String        scopeGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        stewardshipManagementHandler.removeScopeFromElement(connectorUserId, elementGUID, scopeGUID, deleteOptions);
    }


    /**
     * Link a glossary term to an element using the SupplementaryProperties relationship.
     *
     * @param elementGUID unique identifier of the metadata element to link
     * @param glossaryTermGUID identifier of the glossary term to link
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addSupplementaryPropertiesToElement(String                            elementGUID,
                                                    String                            glossaryTermGUID,
                                                    MakeAnchorOptions                 makeAnchorOptions,
                                                    SupplementaryPropertiesProperties properties) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.addSupplementaryPropertiesToElement(connectorUserId, elementGUID, glossaryTermGUID, makeAnchorOptions, properties);
    }


    /**
     * Remove the SupplementaryProperties relationship between a glossary term and an element.
     *
     * @param elementGUID unique identifier of the metadata element to update
     * @param glossaryTermGUID identifier of the glossary term to link
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeSupplementaryPropertiesFromElement(String        elementGUID,
                                                         String        glossaryTermGUID,
                                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        stewardshipManagementHandler.removeSupplementaryPropertiesFromElement(connectorUserId, elementGUID, glossaryTermGUID, deleteOptions);
    }


    /**
     * Link an element to another element using the ResourceList relationship.
     *
     * @param elementGUID identifier of the governance definition to link
     * @param resourceGUID unique identifier of the metadata element to link
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addResourceListToElement(String                 elementGUID,
                                         String                 resourceGUID,
                                         MakeAnchorOptions      makeAnchorOptions,
                                         ResourceListProperties properties) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        stewardshipManagementHandler.addResourceListToElement(connectorUserId, elementGUID, resourceGUID, makeAnchorOptions, properties);
    }


    /**
     * Remove the ResourceList relationship between two elements.
     *
     * @param elementGUID identifier of the governance definition to link
     * @param resourceGUID unique identifier of the metadata element to update
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeResourceListFromElement(String        elementGUID,
                                              String        resourceGUID,
                                              DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        stewardshipManagementHandler.removeResourceListFromElement(connectorUserId, elementGUID, resourceGUID, deleteOptions);
    }


    /**
     * Link an element to another element using the MoreInformation relationship.
     *
     * @param elementGUID identifier of the governance definition to link
     * @param moreInformationGUID unique identifier of the metadata element to link
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addMoreInformationToElement(String                    elementGUID,
                                            String                    moreInformationGUID,
                                            MakeAnchorOptions         makeAnchorOptions,
                                            MoreInformationProperties properties) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        stewardshipManagementHandler.addMoreInformationToElement(connectorUserId, elementGUID, moreInformationGUID, makeAnchorOptions, properties);
    }


    /**
     * Remove the MoreInformation relationship between two elements.
     *
     * @param elementGUID identifier of the governance definition to link
     * @param moreInformationGUID unique identifier of the metadata element to update
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeMoreInformationFromElement(String        elementGUID,
                                                 String        moreInformationGUID,
                                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        stewardshipManagementHandler.removeMoreInformationFromElement(connectorUserId, elementGUID, moreInformationGUID, deleteOptions);
    }


    /**
     * Attach an actor to an element.
     *
     * @param elementGUID            unique identifier of the element (project, product, etc.)
     * @param actorGUID unique identifier of the actor
     * @param makeAnchorOptions         options to control access to open metadata
     * @param relationshipProperties        description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void assignActorToElement(String                    elementGUID,
                                     String                    actorGUID,
                                     MakeAnchorOptions         makeAnchorOptions,
                                     AssignmentScopeProperties relationshipProperties) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        stewardshipManagementHandler.assignActorToElement(connectorUserId, elementGUID, actorGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach an actor from an element.
     *
     * @param elementGUID            unique identifier of the element (project, product, etc.)
     * @param actorGUID unique identifier of the actor
     * @param deleteOptions             options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unassignActorFromElement(String        elementGUID,
                                         String        actorGUID,
                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        stewardshipManagementHandler.unassignActorFromElement(connectorUserId, elementGUID, actorGUID, deleteOptions);
    }


    /**
     * Classify the element with the ConsolidatedDuplicate classification
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setConsolidatedDuplicateClassification(String                          elementGUID,
                                                       ConsolidatedDuplicateProperties properties,
                                                       MakeAnchorOptions               makeAnchorOptions) throws InvalidParameterException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.setConsolidatedDuplicateClassification(connectorUserId, elementGUID, properties, makeAnchorOptions);
    }


    /**
     * Remove the ConsolidatedDuplicate classification from the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearConsolidatedDuplicateClassification(String                elementGUID,
                                                         MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        stewardshipManagementHandler.clearConsolidatedDuplicateClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }


    /**
     * Create a ConsolidatedDuplicateLink relationship between an element and one of the source elements of its properties.
     *
     * @param elementGUID unique identifier of the element that was created with the values from a number of duplicate elements
     * @param sourceElementGUID unique identifier of one of the source elements
     * @param properties properties for the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void linkConsolidatedDuplicateToSourceElement(String                              elementGUID,
                                                         String                              sourceElementGUID,
                                                         ConsolidatedDuplicateLinkProperties properties,
                                                         MakeAnchorOptions                   makeAnchorOptions) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException
    {
        stewardshipManagementHandler.linkConsolidatedDuplicateToSourceElement(connectorUserId,
                                                                              elementGUID,
                                                                              sourceElementGUID,
                                                                              properties,
                                                                              makeAnchorOptions);
    }


    /**
     * Remove a ConsolidatedDuplicateLink relationship between an element and one of its source elements.
     *
     * @param elementGUID unique identifier of the element that was created with the values from a number of duplicate elements
     * @param sourceElementGUID unique identifier of one of the source elements
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void unlinkConsolidatedDuplicateFromSourceElement(String        elementGUID,
                                                             String        sourceElementGUID,
                                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        stewardshipManagementHandler.unlinkConsolidatedDuplicateFromSourceElement(connectorUserId, elementGUID, sourceElementGUID, deleteOptions);
    }


    /**
     * Classify the element to indicate that there are other elements representing the same concept.
     *
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setKnownDuplicateClassification(String                   elementGUID,
                                                KnownDuplicateProperties properties,
                                                MakeAnchorOptions        makeAnchorOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        stewardshipManagementHandler.setKnownDuplicateClassification(connectorUserId, elementGUID, properties, makeAnchorOptions);
    }


    /**
     * Remove the KnownDuplicate classification from the element.
     *
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearKnownDuplicateClassification(String                elementGUID,
                                                  MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        stewardshipManagementHandler.clearKnownDuplicateClassification(connectorUserId, elementGUID, metadataSourceOptions);
    }



    /**
     * Link two elements that represent the same concept.
     *
     * @param elementGUID unique identifier of the element
     * @param peerDuplicateGUID unique identifier of the peer duplicate
     * @param properties properties for the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void linkElementsAsPeerDuplicates(String                      elementGUID,
                                             String                      peerDuplicateGUID,
                                             PeerDuplicateLinkProperties properties,
                                             MakeAnchorOptions           makeAnchorOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        stewardshipManagementHandler.linkElementsAsPeerDuplicates(connectorUserId,
                                                                  elementGUID,
                                                                  peerDuplicateGUID,
                                                                  properties,
                                                                  makeAnchorOptions);
    }


    /**
     * Remove a PeerDuplicateLink relationship between two elements.
     *
     * @param elementGUID unique identifier of the element
     * @param peerDuplicateGUID unique identifier of the peer duplicate
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void unlinkElementsAsPeerDuplicates(String        elementGUID,
                                               String        peerDuplicateGUID,
                                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        stewardshipManagementHandler.unlinkElementsAsPeerDuplicates(connectorUserId, elementGUID, peerDuplicateGUID, deleteOptions);
    }


    /*
     * =====================================================================================================================
     * Cross-cutting element classifications
     */


    /**
     * Classify an element to say that its description is incomplete.
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsIncomplete(String                 elementGUID,
                                  IncompleteProperties   properties,
                                  MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsIncomplete(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the incomplete designation from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsIncomplete(String                elementGUID,
                                    MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsIncomplete(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Classify an element to say that it is a promise to deliver a real-world digital resource/artifact.
     * Once classified, the element is only returned to lineage requests (forLineage=true).
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsPromise(String                 elementGUID,
                                    PromiseProperties      properties,
                                    MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsPromise(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the promise designation from an element - typically because the real-world digital resource/artifact
     * has now been delivered.  Since the classified element is only visible to lineage requests, the supplied
     * options must have forLineage set.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsPromise(String                elementGUID,
                                      MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsPromise(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Classify an element to say that it identifies an object.
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsObjectIdentifier(String                      elementGUID,
                                        ObjectIdentifierProperties  properties,
                                        MetadataSourceOptions       metadataSourceOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsObjectIdentifier(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the object identifier designation from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsObjectIdentifier(String                elementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsObjectIdentifier(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Classify an element to say that it contains reference data.
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsReferenceData(String                   elementGUID,
                                     ReferenceDataProperties  properties,
                                     MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsReferenceData(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the reference data designation from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsReferenceData(String                elementGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsReferenceData(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Classify an element to say that the resource it describes can move location.
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsMobileResource(String                    elementGUID,
                                      MobileResourceProperties  properties,
                                      MetadataSourceOptions     metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsMobileResource(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the mobile resource designation from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsMobileResource(String                elementGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsMobileResource(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Classify an element to say that it describes metadata about instances rather than the instances themselves.
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsInstanceMetadata(String                      elementGUID,
                                        InstanceMetadataProperties  properties,
                                        MetadataSourceOptions       metadataSourceOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsInstanceMetadata(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the instance metadata designation from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsInstanceMetadata(String                elementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsInstanceMetadata(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Classify an element to say that it is an instance of an element in a metadata model.
     *
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsMetamodelInstance(String                       elementGUID,
                                         MetamodelInstanceProperties  properties,
                                         MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        stewardshipManagementHandler.setElementAsMetamodelInstance(connectorUserId, elementGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }


    /**
     * Remove the metamodel instance designation from an element.
     *
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsMetamodelInstance(String                elementGUID,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        stewardshipManagementHandler.clearElementAsMetamodelInstance(connectorUserId, elementGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(elementGUID);
        }
    }
}
