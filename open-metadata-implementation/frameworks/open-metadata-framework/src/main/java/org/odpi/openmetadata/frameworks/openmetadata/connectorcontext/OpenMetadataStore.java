/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.governancecontext.GovernanceContextBundle;
import org.odpi.openmetadata.frameworks.openmetadata.governancecontext.GovernanceContextBundleBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * OpenMetadataStore provides access to metadata elements stored in the metadata repositories.  It is implemented by the
 * abstract class OpenMetadataClient and used by all the connectors to retrieve metadata.
 * <p>
 * The concrete class for OpenMetadataClient is implemented by a metadata repository provider. In Egeria, this class is
 * implemented in the GAF Metadata Management Services.
 */
public class OpenMetadataStore extends ConnectorContextClientBase
{
    private final OpenMetadataClient openMetadataClient;

    /**
     * Constructor for connector context client.
     *
     * @param parentContext connector's context
     * @param localServerName local server where this client is running - used for error handling
     * @param localServiceName local service that his connector is hosted by - used for error handling
     * @param connectorUserId the userId to use with all requests for open metadata
     * @param connectorGUID      the unique identifier that represents this connector in open metadata
     * @param externalSourceGUID unique identifier of the software server capability for the source of metadata
     * @param externalSourceName unique name of the software server capability for the source of metadata
     * @param openMetadataClient client to access the open metadata store
     * @param auditLog logging destination
     * @param maxPageSize max number of elements that can be returned on a query
     */
    public OpenMetadataStore(ConnectorContextBase parentContext,
                             String               localServerName,
                             String               localServiceName,
                             String               connectorUserId,
                             String               connectorGUID,
                             String               externalSourceGUID,
                             String               externalSourceName,
                             OpenMetadataClient   openMetadataClient,
                             AuditLog             auditLog,
                             int                  maxPageSize)
    {
        super(parentContext, localServerName, localServiceName, connectorUserId, connectorGUID, externalSourceGUID, externalSourceName, auditLog, maxPageSize);

        this.openMetadataClient = openMetadataClient;
    }


    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param elementGUID unique identifier for the metadata element
     *
     * @return metadata element properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataElement getMetadataElementByGUID(String  elementGUID) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        return openMetadataClient.getMetadataElementByGUID(connectorUserId,
                                                           elementGUID,
                                                           getGetOptions());
    }


    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param elementGUID unique identifier for the metadata element
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataElement getMetadataElementByGUID(String     elementGUID,
                                                        GetOptions getOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        return openMetadataClient.getMetadataElementByGUID(connectorUserId,
                                                           elementGUID,
                                                           getOptions);
    }



    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataElement getMetadataElementByUniqueName(String  uniqueName,
                                                              String  uniquePropertyName) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        return openMetadataClient.getMetadataElementByUniqueName(connectorUserId,
                                                                 uniqueName,
                                                                 uniquePropertyName,
                                                                 getGetOptions());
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
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataElement getMetadataElementByUniqueName(String     uniqueName,
                                                              String     uniquePropertyName,
                                                              GetOptions getOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        return openMetadataClient.getMetadataElementByUniqueName(connectorUserId,
                                                                 uniqueName,
                                                                 uniquePropertyName,
                                                                 getOptions);
    }

    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataElement getLineageElementByUniqueName(String  uniqueName,
                                                             String  uniquePropertyName) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        GetOptions getOptions = getGetOptions();

        getOptions.setForLineage(true);

        return openMetadataClient.getMetadataElementByUniqueName(connectorUserId,
                                                                 uniqueName,
                                                                 uniquePropertyName,
                                                                 getOptions);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name) and the DELETED status.
     * This method assumes all effective dates, and forLineage and forDuplicateProcessing are false,
     * to cast the widest net.
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     *
     * @return metadata element properties or null if not found
     * @throws InvalidParameterException the unique identifier is null.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataElement getDeletedElementByUniqueName(String  uniqueName,
                                                             String  uniquePropertyName) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return openMetadataClient.getDeletedElementByUniqueName(connectorUserId, uniqueName, uniquePropertyName);
    }


    /**
     * Retrieve the unique identifier of a metadata element using its unique name (typically the qualified name).
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     *
     * @return metadata element unique identifier (guid)
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public String getMetadataElementGUIDByUniqueName(String  uniqueName,
                                                     String  uniquePropertyName) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        return openMetadataClient.getMetadataElementGUIDByUniqueName(connectorUserId,
                                                                     uniqueName,
                                                                     uniquePropertyName,
                                                                     getGetOptions());
    }


    /**
     * Retrieve the unique identifier of a metadata element using its unique name (typically the qualified name).
     *
     * @param uniqueName unique name for the metadata element
     * @param uniquePropertyName name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element unique identifier (guid)
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public String getMetadataElementGUIDByUniqueName(String     uniqueName,
                                                     String     uniquePropertyName,
                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        return openMetadataClient.getMetadataElementGUIDByUniqueName(connectorUserId,
                                                                     uniqueName,
                                                                     uniquePropertyName,
                                                                     getOptions);
    }


    /**
     * Retrieve the metadata elements that contain the requested string.
     *
     * @param searchString name to retrieve
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataElement> findMetadataElementsWithString(String  searchString,
                                                                    int     startFrom,
                                                                    int     pageSize) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return openMetadataClient.findMetadataElementsWithString(connectorUserId,
                                                                 searchString,
                                                                 new SearchOptions(getQueryOptions(startFrom, pageSize)));
    }


    /**
     * Retrieve the metadata elements of the requested type that contain the requested string.
     *
     * @param searchString name to retrieve
     * @param typeName    name of the type to limit the results to (maybe null to mean all types)
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataElement> findMetadataElementsWithString(String  searchString,
                                                                    String  typeName,
                                                                    int     startFrom,
                                                                    int     pageSize) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return openMetadataClient.findMetadataElementsWithString(connectorUserId,
                                                                 searchString,
                                                                 new SearchOptions(getQueryOptions(typeName, startFrom, pageSize)));
    }


    /**
     * Retrieve the metadata elements of the requested type that contain the requested string.
     *
     * @param searchString name to retrieve
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataElement> findMetadataElementsWithString(String        searchString,
                                                                    SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        return openMetadataClient.findMetadataElementsWithString(connectorUserId,
                                                                 searchString,
                                                                 searchOptions);
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier, or description.
     * The breadth of the search is determined by the supplied anchorGUID.
     *
     * @param searchString           name to retrieve
     * @param anchorGUID unique identifier of anchor
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     *
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public AnchorSearchMatches findElementsForAnchor(String              searchString,
                                                     String              anchorGUID,
                                                     SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        return openMetadataClient.findElementsForAnchor(connectorUserId, searchString, anchorGUID, searchOptions);
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier or description.
     * The breadth of the search is determined by the supplied domain name. The results are organized by anchor element.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by anchor.
     * A page may therefore hold fewer anchors than pageSize, and an anchor whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param searchString           name to retrieve
     * @param anchorDomainName name of open metadata type for the domain
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     *
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public List<AnchorSearchMatches> findElementsInAnchorDomain(String              searchString,
                                                                String              anchorDomainName,
                                                                SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        return openMetadataClient.findElementsInAnchorDomain(connectorUserId, searchString, anchorDomainName, searchOptions);
    }


    /**
     * Return a list of elements with the requested search string in their (display, resource)name, qualified name,
     * title, text, summary, identifier or description.
     * The breadth of the search is determined by the supplied scope guid. The results are organized by anchor element.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by anchor.
     * A page may therefore hold fewer anchors than pageSize, and an anchor whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param searchString           name to retrieve
     * @param anchorScopeGUID unique identifier of the scope to use
     * @param searchOptions multiple options to control the query
     *
     * @return list of matching metadata elements (or null if no elements match the name)
     *
     * @throws InvalidParameterException  the qualified name is null
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public List<AnchorSearchMatches> findElementsInAnchorScope(String        searchString,
                                                               String        anchorScopeGUID,
                                                               SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        return openMetadataClient.findElementsInAnchorScope(connectorUserId, searchString, anchorScopeGUID, searchOptions);
    }


    /**
     * Retrieve the metadata elements connected to the supplied element.
     *
     * @param elementGUID unique identifier for the starting metadata element
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     *
     * @return list of related elements
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public RelatedMetadataElementList getRelatedMetadataElements(String  elementGUID,
                                                                 int     startingAtEnd,
                                                                 String  relationshipTypeName,
                                                                 int     startFrom,
                                                                 int     pageSize) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        return openMetadataClient.getRelatedMetadataElements(connectorUserId,
                                                             elementGUID,
                                                             startingAtEnd,
                                                             relationshipTypeName,
                                                             getQueryOptions(startFrom, pageSize));
    }


    /**
     * Retrieve the metadata elements connected to the supplied element.
     *
     * @param elementGUID unique identifier for the starting metadata element
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public RelatedMetadataElementList getRelatedMetadataElements(String       elementGUID,
                                                                 int          startingAtEnd,
                                                                 String       relationshipTypeName,
                                                                 QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        return openMetadataClient.getRelatedMetadataElements(connectorUserId,
                                                             elementGUID,
                                                             startingAtEnd,
                                                             relationshipTypeName,
                                                             queryOptions);
    }



    /**
     * Retrieve the metadata element connected to the supplied element for a relationship type that only allows one
     * relationship to be attached.
     *
     * @param elementGUID            unique identifier for the starting metadata element
     * @param startingAtEnd          indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName   type name of relationships to follow (or null for all)
     *
     * @return list of related elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store or multiple relationships have been returned
     */
    public RelatedMetadataElement getRelatedMetadataElement(String  elementGUID,
                                                            int     startingAtEnd,
                                                            String  relationshipTypeName) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        return openMetadataClient.getRelatedMetadataElement(connectorUserId,
                                                            elementGUID,
                                                            startingAtEnd,
                                                            relationshipTypeName,
                                                            getGetOptions());
    }



    /**
     * Retrieve the metadata element connected to the supplied element for a relationship type that only allows one
     * relationship to be attached.
     *
     * @param elementGUID            unique identifier for the starting metadata element
     * @param startingAtEnd          indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName   type name of relationships to follow (or null for all)
     * @param getOptions             multiple options to control the query
     *
     * @return list of related elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store or multiple relationships have been returned
     */
    public RelatedMetadataElement getRelatedMetadataElement(String     elementGUID,
                                                            int        startingAtEnd,
                                                            String     relationshipTypeName,
                                                            GetOptions getOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        return openMetadataClient.getRelatedMetadataElement(connectorUserId,
                                                            elementGUID,
                                                            startingAtEnd,
                                                            relationshipTypeName,
                                                            getOptions);
    }


    /**
     * Return all the elements that are anchored to an asset plus relationships between these elements and to other elements.
     *
     * @param elementGUID  unique identifier for the element
     * @param startFrom starting element (used in paging through large result sets)
     * @param pageSize maximum number of results to return
     *
     * @return graph of elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public OpenMetadataElementGraph getAnchoredElementsGraph(String elementGUID,
                                                             int    startFrom,
                                                             int    pageSize) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        return openMetadataClient.getAnchoredElementsGraph(connectorUserId, elementGUID, getQueryOptions(startFrom, pageSize));
    }


    /**
     * Return all the elements that are anchored to an asset plus relationships between these elements and to other elements.
     *
     * @param elementGUID  unique identifier for the element
     * @param queryOptions multiple options to control the query
     *
     * @return graph of elements
     *
     * @throws InvalidParameterException  the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public OpenMetadataElementGraph getAnchoredElementsGraph(String       elementGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        return openMetadataClient.getAnchoredElementsGraph(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Return each of the versions of a metadata element.
     *
     * @param elementGUID            unique identifier for the metadata element
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public  List<OpenMetadataElement> getMetadataElementHistory(String                 elementGUID,
                                                                HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                            UserNotAuthorizedException,
                                                                                                            PropertyServerException
    {
        return openMetadataClient.getMetadataElementHistory(connectorUserId, elementGUID, queryOptions);
    }


    /**
     * Retrieve metadata elements with the requested classification containing any of the supplied list of property
     * names exactly matching the supplied value.
     *
     * @param classificationName         name of the classification
     * @param classificationPropertyNames property name to match against
     * @param classificationPropertyValue value to match against
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public List<OpenMetadataElement> getMetadataElementsByClassificationPropertyValue(String       classificationName,
                                                                                      List<String> classificationPropertyNames,
                                                                                      String       classificationPropertyValue,
                                                                                      QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        return openMetadataClient.getMetadataElementsByClassificationPropertyValue(connectorUserId, classificationName, classificationPropertyNames, classificationPropertyValue, queryOptions);
    }


    /**
     * Retrieve metadata elements with the requested classification containing any of the supplied list of property
     * names exactly matching the supplied value.
     *
     * @param classificationName         name of the classification
     * @param classificationPropertyNames property name to match against
     * @param classificationPropertyValue value to match against
     * @param searchOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     *
     * @throws InvalidParameterException  one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem accessing the metadata store
     */
    public List<OpenMetadataElement> findMetadataElementsByClassificationPropertyValue(String                classificationName,
                                                                                       List<String>          classificationPropertyNames,
                                                                                       String                classificationPropertyValue,
                                                                                       SearchOptions         searchOptions) throws InvalidParameterException,
                                                                                                                                   UserNotAuthorizedException,
                                                                                                                                   PropertyServerException
    {
        return openMetadataClient.findMetadataElementsByClassificationPropertyValue(connectorUserId, classificationName, classificationPropertyNames, classificationPropertyValue, searchOptions);
    }


    /**
     * Return each of the versions of a metadata element's classification.
     *
     * @param elementGUID            unique identifier for the metadata element
     * @param classificationName name of the classification to retrieve
     * @param queryOptions multiple options to control the query
     *
     * @return a list of classifications matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public  List<AttachedClassification> getClassificationHistory(String                 elementGUID,
                                                                  String                 classificationName,
                                                                  HistoricalQueryOptions queryOptions) throws InvalidParameterException,
                                                                                                              UserNotAuthorizedException,
                                                                                                              PropertyServerException
    {
        return openMetadataClient.getClassificationHistory(connectorUserId, elementGUID, classificationName, queryOptions);
    }


    /**
     * Retrieve the relationships linking to the supplied elements.
     *
     * @param metadataElementAtEnd1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElementAtEnd2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     *
     * @return list of related elements
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRelationshipList getMetadataElementRelationships(String  metadataElementAtEnd1GUID,
                                                                        String  metadataElementAtEnd2GUID,
                                                                        String  relationshipTypeName,
                                                                        int     startFrom,
                                                                        int     pageSize) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        return openMetadataClient.getMetadataElementRelationships(connectorUserId,
                                                                  metadataElementAtEnd1GUID,
                                                                  metadataElementAtEnd2GUID,
                                                                  relationshipTypeName,
                                                                  getQueryOptions(startFrom, pageSize));
    }


    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of entity classifications to match.
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataElement> findMetadataElements(String                metadataElementTypeName,
                                                          List<String>          metadataElementSubtypeNames,
                                                          SearchProperties      searchProperties,
                                                          SearchClassifications matchClassifications,
                                                          int                   startFrom,
                                                          int                   pageSize) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        return openMetadataClient.findMetadataElements(connectorUserId,
                                                       searchProperties,
                                                       matchClassifications,
                                                       getQueryOptions(metadataElementTypeName, metadataElementSubtypeNames,startFrom, pageSize));
    }


    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications details of the classifications to match
     * @param queryOptions multiple options to control the query
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataElement> findMetadataElements(SearchProperties      searchProperties,
                                                          SearchClassifications matchClassifications,
                                                          QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        return openMetadataClient.findMetadataElements(connectorUserId,
                                                       searchProperties,
                                                       matchClassifications,
                                                       queryOptions);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements(), but returns the number of matching elements rather than the elements
     * themselves.
     *
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countMetadataElements(String                metadataElementTypeName,
                                     List<String>          metadataElementSubtypeNames,
                                     SearchProperties      searchProperties,
                                     SearchClassifications matchClassifications) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        return openMetadataClient.countMetadataElements(connectorUserId,
                                                        searchProperties,
                                                        matchClassifications,
                                                        getQueryOptions(metadataElementTypeName, metadataElementSubtypeNames, 0, 0));
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements(), but returns the number of matching elements rather than the elements
     * themselves.
     *
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications details of the classifications to match
     * @param queryOptions multiple options to control the query
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countMetadataElements(SearchProperties      searchProperties,
                                     SearchClassifications matchClassifications,
                                     QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                UserNotAuthorizedException,
                                                                                PropertyServerException
    {
        return openMetadataClient.countMetadataElements(connectorUserId,
                                                        searchProperties,
                                                        matchClassifications,
                                                        queryOptions);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria, choosing how the count is
     * arrived at.
     *
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications details of the classifications to match
     * @param queryOptions multiple options to control the query
     * @param pushDown when true (the default) the repository counts the matching rows itself, which is fast but
     *                 counts what matches the search rather than what a caller would be given - the retrieval
     *                 applies a visibility check and silently drops what the caller cannot read.  When false the
     *                 elements are retrieved and counted, so the answer agrees with the list at the cost of
     *                 reading every one of them.
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countMetadataElements(SearchProperties      searchProperties,
                                     SearchClassifications matchClassifications,
                                     QueryOptions          queryOptions,
                                     boolean               pushDown) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        return openMetadataClient.countMetadataElements(connectorUserId,
                                                        searchProperties,
                                                        matchClassifications,
                                                        queryOptions,
                                                        pushDown);
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of pages.
     *
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRelationshipList findRelationshipsBetweenMetadataElements(String           relationshipTypeName,
                                                                                 List<String>     relationshipSubtypeNames,
                                                                                 List<String>     end1EntityGUIDs,
                                                                                 List<String>     end2EntityGUIDs,
                                                                                 EndMatchCriteria endMatchCriteria,
                                                                                 SearchProperties searchProperties,
                                                                                 QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException
    {
        return openMetadataClient.findRelationshipsBetweenMetadataElements(connectorUserId,
                                                                           relationshipTypeName,
                                                                           relationshipSubtypeNames,
                                                                           end1EntityGUIDs,
                                                                           end2EntityGUIDs,
                                                                           endMatchCriteria,
                                                                           searchProperties,
                                                                           queryOptions);
    }


    /**
     * Return a list of relationships that match the requested conditions, including the types of the entities
     * that must be at each end.  The results can be received as a series of pages.
     *
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes of
     *                           the named type match too.  It is independent of the end 1 guids: naming the type
     *                           on its own asks for the relationships that start at any entity of that type.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes of
     *                           the named type match too.  It is independent of the end 2 guids.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRelationshipList findRelationshipsBetweenMetadataElements(String           relationshipTypeName,
                                                                                 List<String>     relationshipSubtypeNames,
                                                                                 List<String>     end1EntityGUIDs,
                                                                                 String           end1EntityTypeName,
                                                                                 List<String>     end2EntityGUIDs,
                                                                                 String           end2EntityTypeName,
                                                                                 EndMatchCriteria endMatchCriteria,
                                                                                 SearchProperties searchProperties,
                                                                                 QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException
    {
        return openMetadataClient.findRelationshipsBetweenMetadataElements(connectorUserId,
                                                                           relationshipTypeName,
                                                                           relationshipSubtypeNames,
                                                                           end1EntityGUIDs,
                                                                           end1EntityTypeName,
                                                                           end2EntityGUIDs,
                                                                           end2EntityTypeName,
                                                                           endMatchCriteria,
                                                                           searchProperties,
                                                                           queryOptions);
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search
     * semantics as findRelationshipsBetweenMetadataElements(), but returns the number of matching relationships
     * rather than the relationships themselves.
     *
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countRelationshipsBetweenMetadataElements(String           relationshipTypeName,
                                                          List<String>     relationshipSubtypeNames,
                                                          List<String>     end1EntityGUIDs,
                                                          List<String>     end2EntityGUIDs,
                                                          EndMatchCriteria endMatchCriteria,
                                                          SearchProperties searchProperties,
                                                          QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return openMetadataClient.countRelationshipsBetweenMetadataElements(connectorUserId,
                                                                            relationshipTypeName,
                                                                            relationshipSubtypeNames,
                                                                            end1EntityGUIDs,
                                                                            end2EntityGUIDs,
                                                                            endMatchCriteria,
                                                                            searchProperties,
                                                                            queryOptions);
    }


    /**
     * Return a count of the relationships that match the requested conditions, including the types of the
     * entities that must be at each end.  This has the same search semantics as
     * findRelationshipsBetweenMetadataElements(), but returns the number of matching relationships rather
     * than the relationships themselves.
     *
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if the queryOptions' skipSubtypes flag is true, exclude from) the search results.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes of
     *                           the named type match too.  It is independent of the end 1 guids: naming the type
     *                           on its own asks for the relationships that start at any entity of that type.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes of
     *                           the named type match too.  It is independent of the end 2 guids.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countRelationshipsBetweenMetadataElements(String           relationshipTypeName,
                                                          List<String>     relationshipSubtypeNames,
                                                          List<String>     end1EntityGUIDs,
                                                          String           end1EntityTypeName,
                                                          List<String>     end2EntityGUIDs,
                                                          String           end2EntityTypeName,
                                                          EndMatchCriteria endMatchCriteria,
                                                          SearchProperties searchProperties,
                                                          QueryOptions     queryOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return openMetadataClient.countRelationshipsBetweenMetadataElements(connectorUserId,
                                                                            relationshipTypeName,
                                                                            relationshipSubtypeNames,
                                                                            end1EntityGUIDs,
                                                                            end1EntityTypeName,
                                                                            end2EntityGUIDs,
                                                                            end2EntityTypeName,
                                                                            endMatchCriteria,
                                                                            searchProperties,
                                                                            queryOptions);
    }


    /**
     * Return a count of the relationships that match the requested conditions, choosing how the count is
     * arrived at.
     *
     * @param relationshipTypeName relationship's type.  Null means all types
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param queryOptions multiple options to control the query
     * @param pushDown when true (the default) the repository counts the matching rows itself, which is fast but
     *                 counts what matches the search rather than what a caller would be given - the retrieval
     *                 applies a visibility check and silently drops what the caller cannot read.  When false the
     *                 elements are retrieved and counted, so the answer agrees with the list at the cost of
     *                 reading every one of them.
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the connector is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countRelationshipsBetweenMetadataElements(String           relationshipTypeName,
                                                          List<String>     relationshipSubtypeNames,
                                                          List<String>     end1EntityGUIDs,
                                                          String           end1EntityTypeName,
                                                          List<String>     end2EntityGUIDs,
                                                          String           end2EntityTypeName,
                                                          EndMatchCriteria endMatchCriteria,
                                                          SearchProperties searchProperties,
                                                          QueryOptions     queryOptions,
                                                          boolean          pushDown) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        return openMetadataClient.countRelationshipsBetweenMetadataElements(connectorUserId,
                                                                            relationshipTypeName,
                                                                            relationshipSubtypeNames,
                                                                            end1EntityGUIDs,
                                                                            end1EntityTypeName,
                                                                            end2EntityGUIDs,
                                                                            end2EntityTypeName,
                                                                            endMatchCriteria,
                                                                            searchProperties,
                                                                            queryOptions,
                                                                            pushDown);
    }


    /**
     * Retrieve the relationship using its unique identifier.
     *
     * @param relationshipGUID unique identifier for the relationship
     *
     * @return relationship properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRelationship getRelationshipByGUID(String     relationshipGUID) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        return openMetadataClient.getRelationshipByGUID(connectorUserId, relationshipGUID, getGetOptions());
    }


    /**
     * Retrieve the relationship using its unique identifier.
     *
     * @param relationshipGUID unique identifier for the relationship
     * @param getOptions multiple options to control the query
     *
     * @return relationship properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the connector is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public OpenMetadataRelationship getRelationshipByGUID(String     relationshipGUID,
                                                          GetOptions getOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        return openMetadataClient.getRelationshipByGUID(connectorUserId, relationshipGUID, getOptions);
    }


    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param metadataElementTypeName type name of the new metadata element
     * @param properties properties of the new metadata element
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementInStore(String               metadataElementTypeName,
                                               NewElementProperties properties) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        NewElementOptions newElementOptions = new NewElementOptions(this.getMetadataSourceOptions());

        return openMetadataClient.createMetadataElementInStore(connectorUserId,
                                                               metadataElementTypeName,
                                                               newElementOptions,
                                                               null,
                                                               properties,
                                                               null);
    }


    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param metadataElementTypeName type name of the new metadata element
     * @param effectiveFrom the date when this element is active - null for active on creation
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param properties properties of the new metadata element
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementInStore(String            metadataElementTypeName,
                                               Date              effectiveFrom,
                                               Date              effectiveTo,
                                               ElementProperties properties) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        NewElementOptions    newElementOptions    = new NewElementOptions(getMetadataSourceOptions());

        NewElementProperties newElementProperties = new NewElementProperties(properties);
        newElementProperties.setEffectiveFrom(effectiveFrom);
        newElementProperties.setEffectiveTo(effectiveTo);

        return openMetadataClient.createMetadataElementInStore(connectorUserId,
                                                               metadataElementTypeName,
                                                               newElementOptions,
                                                               null,
                                                               newElementProperties,
                                                               null);
    }


    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param metadataElementTypeName type name of the new metadata element
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param anchorGUID unique identifier of the element that should be the anchor for the new element. Set to null if no anchor,
     *                   or the Anchors classification is included in the initial classifications.
     * @param isOwnAnchor boolean flag to day that the element should be classified as its own anchor once its element
     *                    is created in the repository.
     * @param anchorScopeGUIDs unique identifier of the element that represents a broader scope that the anchor belongs to.
     *                        If anchorScopeGUIDs is null, the value is taken from the anchor element.
     * @param properties properties of the new metadata element
     * @param parentGUID unique identifier of optional parent entity
     * @param parentRelationshipTypeName type of relationship to connect the new element to the parent
     * @param parentRelationshipProperties properties to include in parent relationship
     * @param parentAtEnd1 which end should the parent GUID go in the relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementInStore(String                            metadataElementTypeName,
                                               Map<String, NewElementProperties> initialClassifications,
                                               String                            anchorGUID,
                                               boolean                           isOwnAnchor,
                                               List<String>                      anchorScopeGUIDs,
                                               NewElementProperties              properties,
                                               String                            parentGUID,
                                               String                            parentRelationshipTypeName,
                                               NewElementProperties              parentRelationshipProperties,
                                               boolean                           parentAtEnd1) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        NewElementOptions newElementOptions = new NewElementOptions(this.getMetadataSourceOptions());

        newElementOptions.setAnchorGUID(anchorGUID);
        newElementOptions.setIsOwnAnchor(isOwnAnchor);
        newElementOptions.setAnchorScopeGUIDs(anchorScopeGUIDs);
        newElementOptions.setParentGUID(parentGUID);
        newElementOptions.setParentAtEnd1(parentAtEnd1);
        newElementOptions.setParentRelationshipTypeName(parentRelationshipTypeName);

        return this.createMetadataElementInStore(metadataElementTypeName,
                                                 newElementOptions,
                                                 initialClassifications,
                                                 properties,
                                                 parentRelationshipProperties);

    }


    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param metadataElementTypeName type name of the new element
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties of the new metadata element
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementInStore(String                            metadataElementTypeName,
                                               NewElementOptions                 newElementOptions,
                                               Map<String, NewElementProperties> initialClassifications,
                                               NewElementProperties              properties,
                                               NewElementProperties              parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        String metadataElementGUID = openMetadataClient.createMetadataElementInStore(connectorUserId,
                                                                                     metadataElementTypeName,
                                                                                     newElementOptions,
                                                                                     initialClassifications,
                                                                                     properties,
                                                                                     parentRelationshipProperties);

        if ((metadataElementGUID != null) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementCreation(metadataElementGUID);
        }

        return metadataElementGUID;
    }


    /**
     * Create a new metadata element in the metadata store using the template identified by the templateGUID.
     * The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * The template and any similar anchored objects are
     * copied in this process.
     *
     * @param metadataElementTypeName type name of the new metadata element
     * @param anchorGUID unique identifier of the element that should be the anchor for the new element. Set to null if no anchor,
     *                   or the Anchors classification is included in the initial classifications.
     * @param isOwnAnchor boolean flag to day that the element should be classified as its own anchor once its element
     *                    is created in the repository.
     * @param anchorScopeGUIDs unique identifier of the element that represents a broader scope that the anchor belongs to.
     *                        If anchorScopeGUIDs is null, the value is taken from the anchor element.
     * @param effectiveFrom the date when this element is active - null for active on creation
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the placeholder values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentGUID unique identifier of optional parent entity
     * @param parentRelationshipTypeName type of relationship to connect the new element to the parent
     * @param parentRelationshipProperties properties to include in parent relationship
     * @param parentAtEnd1 which end should the parent GUID go in the parent relationship?
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status, or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementFromTemplate(String                            metadataElementTypeName,
                                                    String                            anchorGUID,
                                                    boolean                           isOwnAnchor,
                                                    List<String>                      anchorScopeGUIDs,
                                                    Date                              effectiveFrom,
                                                    Date                              effectiveTo,
                                                    String                            templateGUID,
                                                    ElementProperties                 replacementProperties,
                                                    Map<String, NewElementProperties> replacementClassifications,
                                                    Map<String, String>               placeholderProperties,
                                                    String                            parentGUID,
                                                    String                            parentRelationshipTypeName,
                                                    ElementProperties                 parentRelationshipProperties,
                                                    boolean                           parentAtEnd1) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        TemplateOptions templateOptions = new TemplateOptions(this.getMetadataSourceOptions());

        templateOptions.setAnchorGUID(anchorGUID);
        templateOptions.setIsOwnAnchor(isOwnAnchor);
        templateOptions.setAnchorScopeGUIDs(anchorScopeGUIDs);
        templateOptions.setAllowRetrieve(false);
        templateOptions.setParentGUID(parentGUID);
        templateOptions.setParentAtEnd1(parentAtEnd1);
        templateOptions.setParentRelationshipTypeName(parentRelationshipTypeName);

        return this.createMetadataElementFromTemplate(metadataElementTypeName,
                                                      templateOptions,
                                                      templateGUID,
                                                      replacementProperties,
                                                      replacementClassifications,
                                                      placeholderProperties,
                                                      this.getNewElementProperties(effectiveFrom,
                                                                                   effectiveTo,
                                                                                   parentRelationshipProperties));
    }


    /**
     * Create a new metadata element in the metadata store using the template identified by the templateGUID.
     * The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * The template and any similar anchored objects are
     * copied in this process.
     *
     * @param metadataElementTypeName expected type name of the new metadata element
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status, or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementFromTemplate(String                            metadataElementTypeName,
                                                    TemplateOptions                   templateOptions,
                                                    String                            templateGUID,
                                                    ElementProperties                 replacementProperties,
                                                    Map<String, NewElementProperties> replacementClassifications,
                                                    Map<String, String>               placeholderProperties,
                                                    NewElementProperties              parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        String metadataElementGUID = openMetadataClient.createMetadataElementFromTemplate(connectorUserId,
                                                                                          metadataElementTypeName,
                                                                                          templateOptions,
                                                                                          templateGUID,
                                                                                          replacementProperties,
                                                                                          replacementClassifications,
                                                                                          placeholderProperties,
                                                                                          parentRelationshipProperties);

        if ((metadataElementGUID != null) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementCreation(metadataElementGUID);
        }

        return metadataElementGUID;
    }


    /**
     * Create/get a new metadata element in the metadata store using the template identified by the templateGUID.
     * The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * The template and any similar anchored objects are
     * copied in this process.
     *
     * @param metadataElementTypeName type name of the new metadata element
     * @param anchorGUID unique identifier of the element that should be the anchor for the new element. Set to null if no anchor,
     *                   or the Anchors classification is included in the initial classifications.
     * @param isOwnAnchor boolean flag to day that the element should be classified as its own anchor once its element
     *                    is created in the repository.
     * @param anchorScopeGUIDs unique identifiers of the elements that represent a broader scope that the anchor belongs to.
     *                        If anchorScopeGUIDs == null, the value is taken from the anchor element.
     * @param effectiveFrom the date when this element is active - null for active on creation
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the placeholder values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentGUID unique identifier of optional parent entity
     * @param parentRelationshipTypeName type of relationship to connect the new element to the parent
     * @param parentRelationshipProperties properties to include in parent relationship
     * @param parentAtEnd1 which end should the parent GUID go in the relationship?
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status, or one of the properties is invalid
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String getMetadataElementFromTemplate(String                            metadataElementTypeName,
                                                 String                            anchorGUID,
                                                 boolean                           isOwnAnchor,
                                                 List<String>                      anchorScopeGUIDs,
                                                 Date                              effectiveFrom,
                                                 Date                              effectiveTo,
                                                 String                            templateGUID,
                                                 ElementProperties                 replacementProperties,
                                                 Map<String, NewElementProperties> replacementClassifications,
                                                 Map<String, String>               placeholderProperties,
                                                 String                            parentGUID,
                                                 String                            parentRelationshipTypeName,
                                                 ElementProperties                 parentRelationshipProperties,
                                                 boolean                           parentAtEnd1) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        TemplateOptions templateOptions = new TemplateOptions(this.getMetadataSourceOptions());

        templateOptions.setAnchorGUID(anchorGUID);
        templateOptions.setIsOwnAnchor(isOwnAnchor);
        templateOptions.setAnchorScopeGUIDs(anchorScopeGUIDs);
        templateOptions.setAllowRetrieve(true);
        templateOptions.setParentGUID(parentGUID);
        templateOptions.setParentAtEnd1(parentAtEnd1);
        templateOptions.setParentRelationshipTypeName(parentRelationshipTypeName);

        return this.createMetadataElementFromTemplate(metadataElementTypeName,
                                                      templateOptions,
                                                      templateGUID,
                                                      replacementProperties,
                                                      replacementClassifications,
                                                      placeholderProperties,
                                                      this.getNewElementProperties(effectiveFrom,
                                                                                   effectiveTo,
                                                                                   parentRelationshipProperties));
    }


    /**
     * Update the properties of a specific metadata element.  The properties must match the type definition associated with the
     * metadata element when it was created.  However, it is possible to update a few properties, or replace all them by
     * the value used in the replaceProperties flag.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param replaceProperties flag to indicate whether to completely replace the existing properties with the new properties, or just update
     *                          the individual properties specified on the request.
     * @param properties new properties for the metadata element
     *
     * @throws InvalidParameterException either the unique identifier or the properties are invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateMetadataElementInStore(String            metadataElementGUID,
                                             boolean           replaceProperties,
                                             ElementProperties properties) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        this.updateMetadataElementInStore(metadataElementGUID, this.getUpdateOptions(!replaceProperties), properties);
    }


    /**
     * Update the properties of a specific metadata element.  The properties must match the type definition associated with the
     * metadata element when it was created.  However, it is possible to update a few properties, or replace all them, by
     * the value used in the replaceProperties flag.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties new properties for the metadata element
     *
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException either the unique identifier or the properties are invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public boolean updateMetadataElementInStore(String            metadataElementGUID,
                                                UpdateOptions     updateOptions,
                                                ElementProperties properties) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        boolean updateOccurred = openMetadataClient.updateMetadataElementInStore(connectorUserId,
                                                                                 metadataElementGUID,
                                                                                 updateOptions,
                                                                                 properties);


        if ((updateOccurred) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }

        return updateOccurred;
    }


    /**
     * Change the unique identifier of a metadata element.  This is used if two different elements are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the element.
     *
     * @param metadataElementGUID     current unique identifier of the metadata element
     * @param metadataSourceOptions   options to control access to open metadata
     * @param newMetadataElementGUID  new unique identifier for the metadata element
     *
     * @throws InvalidParameterException  either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void reIdentifyMetadataElementInStore(String                metadataElementGUID,
                                                 MetadataSourceOptions metadataSourceOptions,
                                                 String                newMetadataElementGUID) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        openMetadataClient.reIdentifyMetadataElementInStore(connectorUserId,
                                                            metadataElementGUID,
                                                            metadataSourceOptions,
                                                            newMetadataElementGUID);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(newMetadataElementGUID);
        }
    }


    /**
     * Change the type of a metadata element.  Typically, this action is taken to move an element's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the element.
     *
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newTypeName            name of the new type for the metadata element
     *
     * @throws InvalidParameterException  the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void reTypeMetadataElementInStore(String                metadataElementGUID,
                                             MetadataSourceOptions metadataSourceOptions,
                                             String                newTypeName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        openMetadataClient.reTypeMetadataElementInStore(connectorUserId,
                                                        metadataElementGUID,
                                                        metadataSourceOptions,
                                                        newTypeName);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Change the home repository of a metadata element.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this element moves to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param metadataElementGUID           unique identifier of the metadata element to update
     * @param metadataSourceOptions         options to control access to open metadata
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     *
     * @throws InvalidParameterException  the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void reHomeMetadataElementInStore(String                metadataElementGUID,
                                             MetadataSourceOptions metadataSourceOptions,
                                             String                newHomeMetadataCollectionId,
                                             String                newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        openMetadataClient.reHomeMetadataElementInStore(connectorUserId,
                                                        metadataElementGUID,
                                                        metadataSourceOptions,
                                                        newHomeMetadataCollectionId,
                                                        newHomeMetadataCollectionName);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Update the zone membership to increase its visibility.  The publishZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define publishZones.
     *
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    public  void publishMetadataElement(String                metadataElementGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        openMetadataClient.publishMetadataElement(connectorUserId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Update the zone membership to reduce its visibility.  The defaultZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define defaultZones.
     *
     * @param metadataElementGUID    unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void withdrawMetadataElement(String                metadataElementGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        openMetadataClient.withdrawMetadataElement(connectorUserId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Undo the last update to a metadata element, restoring its previous version.  Undo works on the one element.
     *
     * @param metadataElementGUID    unique identifier of the metadata element
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the element has no previous version
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void undoMetadataElementUpdate(String                metadataElementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        openMetadataClient.undoMetadataElementUpdate(connectorUserId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Reverse the delete or archive that removed a metadata element.  Everything the same delete or archive changed -
     * the members a cascaded delete removed, the elements an archive classified - is restored with it.  A purged element
     * can not be restored.
     *
     * @param metadataElementGUID    unique identifier of the metadata element
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the element is neither deleted nor archived
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void restoreMetadataElementInStore(String                metadataElementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.restoreMetadataElementInStore(connectorUserId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Check, and correct, the governance zones and anchor ownership held in Anchors classifications.  These record the zones that
     * govern each element - its own if it has a ZoneMembership classification, otherwise its anchor's - and are
     * used to filter searches by the zones the caller can read.  They can be out of date in a repository populated
     * before the server maintained them, or for elements loaded from an open metadata archive.  With a unique
     * identifier, the element is checked, and if it is an anchor, so are its members.  With null, every element in
     * the repository is checked.  Each correction is sent to the repository that owns the classification, so
     * reference copies are corrected through the cohort member that owns them.  If any element can not be checked
     * or corrected, the request fails with PropertyServerException once every element has been checked; the
     * corrections that could be made are kept.
     *
     * @param metadataElementGUID    unique identifier of the element to check, or null for the whole repository
     * @param metadataSourceOptions  options to control access to open metadata
     * @return number of Anchors classifications that were corrected
     *
     * @throws InvalidParameterException  the element is not known or not visible to the caller
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store, or some elements could not be checked or corrected
     */
    public long resynchronizeAnchorsZoneMembership(String                metadataElementGUID,
                                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        return openMetadataClient.resynchronizeAnchorsZoneMembership(connectorUserId, metadataElementGUID, metadataSourceOptions);
    }


    /**
     * Undo the last update to a relationship, restoring its previous properties.
     *
     * @param relationshipGUID       unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the relationship has no previous version
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void undoRelationshipUpdate(String                relationshipGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        openMetadataClient.undoRelationshipUpdate(connectorUserId, relationshipGUID, metadataSourceOptions);
    }


    /**
     * Restore a soft-deleted relationship.  Both its ends must be active.
     *
     * @param relationshipGUID       unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  the unique identifier is invalid in some way, or the relationship is not deleted, or one of its ends is not active
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void restoreRelationshipInStore(String                relationshipGUID,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        openMetadataClient.restoreRelationshipInStore(connectorUserId, relationshipGUID, metadataSourceOptions);
    }


    /**
     * Update the effectivity dates control the visibility of the element through specific APIs.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateMetadataElementEffectivityInStore(String metadataElementGUID,
                                                        Date   effectiveFrom,
                                                        Date   effectiveTo) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        this.updateMetadataElementEffectivityInStore(metadataElementGUID,
                                                     this.getMetadataSourceOptions(),
                                                     effectiveFrom,
                                                     effectiveTo);
    }


    /**
     * Update the effectivity dates control the visibility of the element through specific APIs.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateMetadataElementEffectivityInStore(String                metadataElementGUID,
                                                        MetadataSourceOptions metadataSourceOptions,
                                                        Date                  effectiveFrom,
                                                        Date                  effectiveTo) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.updateMetadataElementEffectivityInStore(connectorUserId,
                                                                   metadataElementGUID,
                                                                   metadataSourceOptions,
                                                                   effectiveFrom,
                                                                   effectiveTo);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Delete a specific metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param cascadedDelete     boolean indicating whether the delete request can cascade to dependent elements
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to delete this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void deleteMetadataElementInStore(String  metadataElementGUID,
                                             boolean cascadedDelete) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {


        this.deleteMetadataElementInStore(metadataElementGUID, getDeleteOptions(cascadedDelete));
    }


    /**
     * Delete a specific metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param deleteOptions options for a delete request
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to delete this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void deleteMetadataElementInStore(String        metadataElementGUID,
                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        openMetadataClient.deleteMetadataElementInStore(connectorUserId,
                                                        metadataElementGUID,
                                                        deleteOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementDelete(metadataElementGUID);
        }
    }


    /**
     * Archive a specific metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to delete this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void archiveMetadataElementInStore(String        metadataElementGUID,
                                              DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        openMetadataClient.archiveMetadataElementInStore(connectorUserId, metadataElementGUID, deleteOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementDelete(metadataElementGUID);
        }
    }


    /**
     * Add a new classification to the metadata element.  Note that only one classification with the same name can be attached to
     * a metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName name of the classification to add (if the classification is already present then use reclassify)
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties properties to store in the new classification.  These must conform to the valid properties associated with the
     *                   classification name
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void classifyMetadataElementInStore(String                metadataElementGUID,
                                               String                classificationName,
                                               MetadataSourceOptions metadataSourceOptions,
                                               NewElementProperties  properties) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(connectorUserId,
                                                          metadataElementGUID,
                                                          classificationName,
                                                          metadataSourceOptions,
                                                          properties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Update the properties of a classification that is currently attached to a specific metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param replaceProperties flag to indicate whether to completely replace the existing properties with the new properties, or just update
     *                          the individual properties specified on the request.
     * @param properties new properties for the classification
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the connector is not authorized to update this element/classification
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reclassifyMetadataElementInStore(String            metadataElementGUID,
                                                 String            classificationName,
                                                 boolean           replaceProperties,
                                                 ElementProperties properties) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        this.reclassifyMetadataElementInStore(metadataElementGUID,
                                              classificationName,
                                              getUpdateOptions(!replaceProperties),
                                              properties);
    }


    /**
     * Update the properties of a classification that is currently attached to a specific metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @param properties new properties for the classification
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the connector is not authorized to update this element/classification
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reclassifyMetadataElementInStore(String            metadataElementGUID,
                                                 String            classificationName,
                                                 UpdateOptions     updateOptions,
                                                 ElementProperties properties) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(connectorUserId,
                                                            metadataElementGUID,
                                                            classificationName,
                                                            updateOptions,
                                                            properties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Update the effectivity dates of a specific classification attached to a metadata element.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateClassificationEffectivityInStore(String                metadataElementGUID,
                                                       String                classificationName,
                                                       MetadataSourceOptions metadataSourceOptions,
                                                       Date                  effectiveFrom,
                                                       Date                  effectiveTo) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.updateClassificationEffectivityInStore(connectorUserId,
                                                                  metadataElementGUID,
                                                                  classificationName,
                                                                  metadataSourceOptions,
                                                                  effectiveFrom,
                                                                  effectiveTo);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Remove the named classification from a specific metadata element.
     *
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to remove
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to remove this classification
     * @throws PropertyServerException a problem with the metadata store
     */
    public void declassifyMetadataElementInStore(String                metadataElementGUID,
                                                 String                classificationName,
                                                 MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(connectorUserId,
                                                            metadataElementGUID,
                                                            classificationName,
                                                            metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(metadataElementGUID);
        }
    }


    /**
     * Create a relationship between two metadata elements.  It is important to put the right element at each end of the relationship
     * according to the type definition since this will affect how the relationship is interpreted.
     *
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param properties the properties of the relationship
     *
     * @return unique identifier of the new relationship
     *
     * @throws InvalidParameterException the unique identifier's of the metadata elements are null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createRelatedElementsInStore(String            relationshipTypeName,
                                               String            metadataElement1GUID,
                                               String            metadataElement2GUID,
                                               Date              effectiveFrom,
                                               Date              effectiveTo,
                                               ElementProperties properties) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        return this.createRelatedElementsInStore(relationshipTypeName,
                                                 metadataElement1GUID,
                                                 metadataElement2GUID,
                                                 null,
                                                 this.getNewElementProperties(effectiveFrom,
                                                                              effectiveTo,
                                                                              properties));
    }


    /**
     * Create a relationship between two metadata elements.  It is important to put the right element at each end of the relationship
     * according to the type definition since this will affect how the relationship is interpreted.
     *
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties the properties of the relationship
     *
     * @return unique identifier of the new relationship
     *
     * @throws InvalidParameterException the unique identifier's of the metadata elements are null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the connector is not authorized to create this type of relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createRelatedElementsInStore(String                relationshipTypeName,
                                               String                metadataElement1GUID,
                                               String                metadataElement2GUID,
                                               MakeAnchorOptions     makeAnchorOptions,
                                               NewElementProperties  properties) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        String relationshipGUID = openMetadataClient.createRelatedElementsInStore(connectorUserId,
                                                                                  relationshipTypeName,
                                                                                  metadataElement1GUID,
                                                                                  metadataElement2GUID,
                                                                                  makeAnchorOptions,
                                                                                  properties);

        if ((relationshipGUID != null) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementCreation(relationshipGUID);
        }

        return relationshipGUID;
    }


    /**
     * Update the properties associated with a relationship.
     *
     * @param relationshipGUID unique identifier of the relationship to update
     * @param updateOptions provides a structure for the additional options when updating a relationship.
     * @param properties new properties for the relationship
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the connector is not authorized to update this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateRelatedElementsInStore(String            relationshipGUID,
                                             UpdateOptions     updateOptions,
                                             ElementProperties properties) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        openMetadataClient.updateRelationshipInStore(connectorUserId,
                                                     relationshipGUID,
                                                     updateOptions,
                                                     properties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(relationshipGUID);
        }
    }


    /**
     * Update the effectivity dates of a specific relationship between metadata elements.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param relationshipGUID unique identifier of the relationship to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateRelatedElementsEffectivityInStore(String                relationshipGUID,
                                                        MetadataSourceOptions metadataSourceOptions,
                                                        Date                  effectiveFrom,
                                                        Date                  effectiveTo) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.updateRelationshipEffectivityInStore(connectorUserId,
                                                                relationshipGUID,
                                                                metadataSourceOptions,
                                                                effectiveFrom,
                                                                effectiveTo);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(relationshipGUID);
        }
    }


    /**
     * Delete a relationship between two metadata elements.
     *
     * @param relationshipGUID unique identifier of the relationship to delete
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to delete this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void deleteRelationshipInStore(String  relationshipGUID) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        this.deleteRelationshipInStore(relationshipGUID, this.getDeleteOptions(false));
    }


    /**
     * Delete a relationship between two metadata elements.
     *
     * @param relationshipGUID unique identifier of the relationship to delete
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to delete this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void deleteRelationshipInStore(String        relationshipGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        openMetadataClient.deleteRelationshipInStore(connectorUserId,
                                                     relationshipGUID,
                                                     deleteOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementDelete(relationshipGUID);
        }
    }


    /**
     * Change the unique identifier of a relationship.  This is used if two different relationships are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the relationship.
     *
     * @param relationshipGUID       current unique identifier of the relationship
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newRelationshipGUID    new unique identifier for the relationship
     *
     * @throws InvalidParameterException  either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this relationship
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void reIdentifyRelationshipInStore(String                relationshipGUID,
                                              MetadataSourceOptions metadataSourceOptions,
                                              String                newRelationshipGUID) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        openMetadataClient.reIdentifyRelationshipInStore(connectorUserId,
                                                         relationshipGUID,
                                                         metadataSourceOptions,
                                                         newRelationshipGUID);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(newRelationshipGUID);
        }
    }


    /**
     * Change the type of a relationship.  Typically, this action is taken to move a relationship's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the relationship.
     *
     * @param relationshipGUID       unique identifier of the relationship to update
     * @param metadataSourceOptions  options to control access to open metadata
     * @param newTypeName            name of the new type for the relationship
     *
     * @throws InvalidParameterException  the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this relationship
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void reTypeRelationshipInStore(String                relationshipGUID,
                                          MetadataSourceOptions metadataSourceOptions,
                                          String                newTypeName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        openMetadataClient.reTypeRelationshipInStore(connectorUserId,
                                                     relationshipGUID,
                                                     metadataSourceOptions,
                                                     newTypeName);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(relationshipGUID);
        }
    }


    /**
     * Change the home repository of a relationship.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this relationship moves to
     * working from a different repository in the open metadata repository cohort.
     *
     * @param relationshipGUID              unique identifier of the relationship to update
     * @param metadataSourceOptions         options to control access to open metadata
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     *
     * @throws InvalidParameterException  the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the connector is not authorized to update this relationship
     * @throws PropertyServerException    a problem with the metadata store
     */
    public void reHomeRelationshipInStore(String                relationshipGUID,
                                          MetadataSourceOptions metadataSourceOptions,
                                          String                newHomeMetadataCollectionId,
                                          String                newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        openMetadataClient.reHomeRelationshipInStore(connectorUserId,
                                                     relationshipGUID,
                                                     metadataSourceOptions,
                                                     newHomeMetadataCollectionId,
                                                     newHomeMetadataCollectionName);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(relationshipGUID);
        }
    }


    /**
     * Return the changes made to open metadata since a watermark, oldest first.  Each change is a new version of
     * an element, relationship or classification.  The result includes the watermark to pass on the next
     * request, so that the caller can follow the changes without missing or repeating one.  A change that
     * alters what was previously understood to be true - a restore, an element marked as superseded, or
     * effectivity dates set in the past - is marked as a restatement.
     * <br><br>
     * A change appears once it has settled, which is a few seconds after it was made.  Purged elements,
     * relationships and classifications do not appear: a purge leaves nothing behind.
     *
     * @param watermark the nextWatermark returned by the previous request - null to start from the earliest change
     * @param toTime the time to stop at - null for all the changes that have settled
     * @param maxChanges the number of changes wanted - 0 for the default.  More are returned if more changes
     *                   than this were made at the same time.
     * @return the changes and the next watermark
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws PropertyServerException a problem accessing the metadata store, or it does not keep the versions
     *                                 of its elements
     */
    public OpenMetadataChangeList getMetadataChanges(Date watermark,
                                                     Date toTime,
                                                     int  maxChanges) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        return openMetadataClient.getMetadataChanges(connectorUserId, watermark, toTime, maxChanges);
    }


    /**
     * Return the governance context of an element as it was at a point in time: its zones and governance
     * classifications, the glossary terms, data value specifications and valid values assigned to it and to
     * its schema attributes, the governance definitions, licenses, certifications and agreements that cover
     * it, and its external references.  The context is returned in a canonical form with its fingerprint.
     * The same governance context always has the same fingerprint.
     *
     * @param elementGUID unique identifier of the element
     * @param asOfTime the time to read the repository as of - null for now.  Supply a time to get a bundle
     *                 that can be reproduced later.
     * @param effectiveTime the time that the classifications and relationships must be effective at - null to
     *                      use the asOfTime
     * @return bundle
     * @throws InvalidParameterException the element is not known at the requested time
     * @throws UserNotAuthorizedException the user is not permitted to read the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public GovernanceContextBundle getGovernanceContextBundle(String elementGUID,
                                                              Date   asOfTime,
                                                              Date   effectiveTime) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        GovernanceContextBundleBuilder bundleBuilder = new GovernanceContextBundleBuilder(openMetadataClient);

        return bundleBuilder.getGovernanceContextBundle(connectorUserId, elementGUID, asOfTime, effectiveTime);
    }
}
