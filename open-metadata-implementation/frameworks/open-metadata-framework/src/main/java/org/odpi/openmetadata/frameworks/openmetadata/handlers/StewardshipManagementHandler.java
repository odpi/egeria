/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.converters.MetadataRelationshipSummaryConverter;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.AssignmentScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.RunMetricsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.DigitalResourceOriginProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.MoreInformationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.ResourceListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.AccountingCodesProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.SecurityTagsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ZoneMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.enums.TermAssignmentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.IncompleteProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.PromiseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.InstanceMetadataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.MetamodelInstanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.ObjectIdentifierProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.MobileResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.referencedata.ReferenceDataProperties;


/**
 * StewardshipExchangeClient is the client for assigning relationships and classifications that help govern both metadata and its associated
 * resources.
 */
public class StewardshipManagementHandler extends OpenMetadataHandlerBase
{
    final protected MetadataRelationshipSummaryConverter<MetadataRelationshipSummary> metadataRelationshipSummaryConverter;

    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param localServiceName            local service name
     * @param openMetadataClient     access to open metadata
     */
    public StewardshipManagementHandler(String             localServerName,
                                        AuditLog           auditLog,
                                        String             localServiceName,
                                        OpenMetadataClient openMetadataClient)
    {
        super(localServerName,
              auditLog,
              localServiceName,
              openMetadataClient,
              OpenMetadataType.OPEN_METADATA_ROOT.typeName);

        this.metadataRelationshipSummaryConverter = new MetadataRelationshipSummaryConverter<>(propertyHelper,
                                                                                               localServiceName,
                                                                                               localServerName);
    }


    /**
     * Create a new handler.
     *
     * @param template        properties to copy
     * @param specificTypeName   subtype to control handler
     */
    public StewardshipManagementHandler(StewardshipManagementHandler template,
                                        String                       specificTypeName)
    {
        super(template, specificTypeName);

        this.metadataRelationshipSummaryConverter = new MetadataRelationshipSummaryConverter<>(propertyHelper,
                                                                                               localServiceName,
                                                                                               localServerName);
    }


    /**
     * Return information about the elements classified with the confidence classification.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getConfidenceClassifiedElements(String              userId,
                                                                         boolean             returnSpecificLevel,
                                                                         int                 levelIdentifier,
                                                                         QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                  UserNotAuthorizedException,
                                                                                                                  PropertyServerException
    {
        final String methodName = "getConfidenceClassifiedElements";

        return this.getGovernanceDataClassifiedElements(userId,
                                                        OpenMetadataType.CONFIDENCE_CLASSIFICATION.typeName,
                                                        OpenMetadataProperty.CONFIDENCE_LEVEL.name,
                                                        returnSpecificLevel,
                                                        levelIdentifier,
                                                        queryOptions,
                                                        methodName);
    }


    /**
     * Return information about the elements classified with the impact classification.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getImpactClassifiedElements(String              userId,
                                                                    boolean             returnSpecificLevel,
                                                                    int                 levelIdentifier,
                                                                    QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        final String methodName = "getImpactClassifiedElements";

        return this.getGovernanceDataClassifiedElements(userId,
                                                        OpenMetadataType.IMPACT_CLASSIFICATION.typeName,
                                                        OpenMetadataProperty.SEVERITY_LEVEL.name,
                                                        returnSpecificLevel,
                                                        levelIdentifier,
                                                        queryOptions,
                                                        methodName);
    }



    /**
     * Return information about the elements classified with the criticality classification.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getCriticalityClassifiedElements(String              userId,
                                                                         boolean             returnSpecificLevel,
                                                                         int                 levelIdentifier,
                                                                         QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                  UserNotAuthorizedException,
                                                                                                                  PropertyServerException
    {
        final String methodName = "getCriticalityClassifiedElements";

        return this.getGovernanceDataClassifiedElements(userId,
                                                        OpenMetadataType.CRITICALITY_CLASSIFICATION.typeName,
                                                        OpenMetadataProperty.CRITICALITY_LEVEL.name,
                                                        returnSpecificLevel,
                                                        levelIdentifier,
                                                        queryOptions,
                                                        methodName);
    }


    /**
     * Return information about the elements classified with the confidentiality classification.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getConfidentialityClassifiedElements(String              userId,
                                                                             boolean             returnSpecificLevel,
                                                                             int                 levelIdentifier,
                                                                             QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        final String methodName = "getConfidentialityClassifiedElements";

        return this.getGovernanceDataClassifiedElements(userId,
                                                        OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                                        OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name,
                                                        returnSpecificLevel,
                                                        levelIdentifier,
                                                        queryOptions,
                                                        methodName);
    }


    /**
     * Return information about the elements classified with the retention classification.
     *
     * @param userId calling user
     * @param returnSpecificLevel should the results be filtered by retentionBasis?
     * @param retentionBasis the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getRetentionClassifiedElements(String              userId,
                                                                        boolean             returnSpecificLevel,
                                                                        int                 retentionBasis,
                                                                        QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 PropertyServerException
    {
        final String methodName = "getRetentionClassifiedElements";

        return this.getGovernanceDataClassifiedElements(userId,
                                                        OpenMetadataType.RETENTION_CLASSIFICATION.typeName,
                                                        OpenMetadataProperty.RETENTION_BASIS.name,
                                                        returnSpecificLevel,
                                                        retentionBasis,
                                                        queryOptions,
                                                        methodName);
    }


    /**
     * Return information about the elements classified with the retention classification.
     *
     * @param userId calling user
     * @param classificationName required classification name
     * @param identifierPropertyName name of property used to
     * @param returnSpecificLevel should the results be filtered by levelIdentifier?
     * @param levelIdentifier the identifier to filter by (if returnSpecificLevel=true)
     * @param queryOptions multiple options to control the query
     * @param methodName calling method
     *
     * @return list of elements
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    private List<OpenMetadataRootElement> getGovernanceDataClassifiedElements(String              userId,
                                                                              String              classificationName,
                                                                              String              identifierPropertyName,
                                                                              boolean             returnSpecificLevel,
                                                                              int                 levelIdentifier,
                                                                              QueryOptions        queryOptions,
                                                                              String              methodName) throws InvalidParameterException,
                                                                                                                     UserNotAuthorizedException,
                                                                                                                     PropertyServerException
    {
        if (returnSpecificLevel)
        {
            List<PropertyCondition> propertyConditions = propertyHelper.addIntProperty(null,
                                                                                       identifierPropertyName,
                                                                                       levelIdentifier,
                                                                                       PropertyComparisonOperator.EQ);

            List<OpenMetadataElement> matchingElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 propertyHelper.getSearchClassifications(propertyConditions, classificationName),
                                                                                                 queryOptions);

            return super.convertRootElements(userId, matchingElements, queryOptions, methodName);
        }
        else
        {
            return super.getElementsByClassification(userId,
                                                     classificationName,
                                                     queryOptions);
        }
    }


    /**
     * Return information about the contents of a subject area such as the glossaries, reference data sets and quality definitions.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getSecurityTaggedElements(String                    userId,
                                                                   List<String>              securityLabels,
                                                                   Map<String, Object>       securityProperties,
                                                                   QueryOptions              queryOptions) throws InvalidParameterException,
                                                                                                                  UserNotAuthorizedException,
                                                                                                                  PropertyServerException
    {
        final String methodName = "getSecurityTaggedElements";

        List<PropertyCondition> propertyConditions = propertyHelper.addStringArrayToSearchCondition(null,
                                                                                                    OpenMetadataProperty.SECURITY_LABELS.name,
                                                                                                    securityLabels,
                                                                                                    PropertyComparisonOperator.EQ);
        propertyConditions = propertyHelper.addObjectMapToSearchCondition(propertyConditions,
                                                                          OpenMetadataProperty.SECURITY_PROPERTIES.name,
                                                                          securityProperties,
                                                                          PropertyComparisonOperator.EQ);

        if (propertyConditions != null)
        {
            List<OpenMetadataElement> matchingElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 propertyHelper.getSearchClassifications(propertyConditions, OpenMetadataType.SECURITY_TAGS_CLASSIFICATION.typeName),
                                                                                                 queryOptions);

            return convertRootElements(userId, matchingElements, queryOptions, methodName);
        }
        else
        {
            return super.getElementsByClassification(userId,
                                                     OpenMetadataType.SECURITY_TAGS_CLASSIFICATION.typeName,
                                                     queryOptions);
        }
    }


    /**
     * Return information about the contents of a subject area such as the glossaries, reference data sets and quality definitions.
     *
     * @param userId calling user
     * @param owner unique identifier for the owner
     * @param queryOptions multiple options to control the query
     *
     * @return list of element stubs
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getOwnersElements(String              userId,
                                                          String              owner,
                                                          QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        final String methodName = "getOwnersElements";

        final String nameParameterName = "owner";

        propertyHelper.validateGUID(owner, nameParameterName, methodName);

        return this.getElementsByClassification(userId,
                                                OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName,
                                                owner,
                                                Collections.singletonList(OpenMetadataProperty.OWNER.name),
                                                queryOptions,
                                                methodName);
    }


    /**
     * Return information about the assets from a specific origin.
     *
     * @param userId calling user
     * @param properties values to search on - null means any value
     * @param queryOptions multiple options to control the query
     *
     * @return list of the assets
     *
     * @throws InvalidParameterException qualifiedName or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<OpenMetadataRootElement> getElementsByOrigin(String                          userId,
                                                             DigitalResourceOriginProperties properties,
                                                             QueryOptions                    queryOptions) throws InvalidParameterException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 PropertyServerException

    {
        final String methodName = "getElementsByOrigin";

        List<PropertyCondition> propertyConditions = null;

        if (properties != null)
        {
            propertyConditions = propertyHelper.addStringProperty(null,
                                                                  OpenMetadataProperty.ORGANIZATION.name,
                                                                  properties.getOrganization(),
                                                                  PropertyComparisonOperator.EQ);
            propertyConditions = propertyHelper.addStringProperty(propertyConditions,
                                                                  OpenMetadataProperty.BUSINESS_CAPABILITY.name,
                                                                  properties.getBusinessCapability(),
                                                                  PropertyComparisonOperator.EQ);
            propertyConditions = propertyHelper.addStringMapToSearchCondition(propertyConditions,
                                                                              OpenMetadataProperty.OTHER_ORIGIN_VALUES.name,
                                                                              properties.getOtherOriginValues(),
                                                                              PropertyComparisonOperator.EQ);
        }

        if (propertyConditions != null)
        {
            List<OpenMetadataElement> matchingElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 propertyHelper.getSearchClassifications(propertyConditions, OpenMetadataType.DIGITAL_RESOURCE_ORIGIN_CLASSIFICATION.typeName),
                                                                                                 queryOptions);

            return super.convertRootElements(userId, matchingElements, queryOptions, methodName);
        }
        else
        {
            return super.getElementsByClassification(userId,
                                                     OpenMetadataType.DIGITAL_RESOURCE_ORIGIN_CLASSIFICATION.typeName,
                                                     queryOptions);
        }
    }


    /**
     * Retrieve the glossary terms linked via a "SemanticAssignment" relationship to the requested element.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getMeanings(String               userId,
                                                     String               elementGUID,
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
        final String methodName = "getMeanings";

        return this.getSemanticRelationships(userId,
                                             elementGUID,
                                             1,
                                             expression,
                                             description,
                                             status,
                                             returnSpecificConfidence,
                                             confidence,
                                             createdBy,
                                             steward,
                                             source,
                                             queryOptions,
                                             methodName);
    }


    /**
     * Retrieve the glossary terms linked via a "SemanticAssignment" relationship to the requested element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param startingAtEnd which end?
     * @param expression       Optional relationship property  to match
     * @param description       Optional relationship property  to match
     * @param status       Optional relationship property  to match
     * @param returnSpecificConfidence  should it match on the confidence value
     * @param confidence       Optional relationship property  to match
     * @param createdBy       Optional relationship property  to match
     * @param steward       Optional relationship property  to match
     * @param source       Optional relationship property  to match
     * @param queryOptions multiple options to control the query
     * @param methodName   calling method
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    private List<OpenMetadataRootElement> getSemanticRelationships(String               userId,
                                                                   String               elementGUID,
                                                                   int                  startingAtEnd,
                                                                   String               expression,
                                                                   String               description,
                                                                   TermAssignmentStatus status,
                                                                   boolean              returnSpecificConfidence,
                                                                   int                  confidence,
                                                                   String               createdBy,
                                                                   String               steward,
                                                                   String               source,
                                                                   QueryOptions         queryOptions,
                                                                   String               methodName) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException

    {
        RelatedMetadataElementList relatedMetadataElements = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                           elementGUID,
                                                                                                           startingAtEnd,
                                                                                                           OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName,
                                                                                                           queryOptions);

        if ((relatedMetadataElements != null) && (relatedMetadataElements.getElementList() != null))
        {
            List<RelatedMetadataElement> matchedElements = relatedMetadataElements.getElementList();

            matchedElements = this.matchElements(matchedElements, OpenMetadataProperty.EXPRESSION.name, expression);
            matchedElements = this.matchElements(matchedElements, OpenMetadataProperty.DESCRIPTION.name, description);
            matchedElements = this.matchElements(matchedElements, OpenMetadataProperty.CREATED_BY.name, createdBy);
            matchedElements = this.matchElements(matchedElements, OpenMetadataProperty.STEWARD.name, steward);
            matchedElements = this.matchElements(matchedElements, OpenMetadataProperty.SOURCE.name, source);
            if (returnSpecificConfidence)
            {
                matchedElements = this.matchElements(matchedElements, OpenMetadataProperty.CONFIDENCE.name, confidence);
            }

            matchedElements = this.matchElements(matchedElements, status);

            return super.convertRelatedRootElements(userId, matchedElements, queryOptions, methodName);
        }

        return null;
    }


    /**
     * Return the list of related elements that have a matching property name.
     *
     * @param relatedMetadataElements starting list of elements
     * @param propertyName name of property
     * @param propertyValue value to match on
     * @return matched elements
     */
    private List<RelatedMetadataElement> matchElements(List<RelatedMetadataElement> relatedMetadataElements,
                                                       String                       propertyName,
                                                       String                       propertyValue)
    {
        if ((relatedMetadataElements == null) || (relatedMetadataElements.isEmpty()) || (propertyValue == null))
        {
            return relatedMetadataElements;
        }
        else // match on a specific value
        {
            List<RelatedMetadataElement> matchedElements = new ArrayList<>();

            for (RelatedMetadataElement relatedMetadataElement : relatedMetadataElements)
            {
                if (relatedMetadataElement != null)
                {
                    ElementProperties relationshipProperties = relatedMetadataElement.getRelationshipProperties();

                    if (relationshipProperties != null)
                    {
                        PropertyValue relationshipPropertyValue = relationshipProperties.getPropertyValue(propertyName);

                        if (relationshipPropertyValue != null)
                        {
                            if (relationshipPropertyValue.valueAsString().equals(propertyValue))
                            {
                                matchedElements.add(relatedMetadataElement);
                            }
                        }
                    }
                }
            }

            return matchedElements;
        }
    }


    /**
     * Return the list of related elements that have a matching property name.
     *
     * @param relatedMetadataElements starting list of elements
     * @param propertyName name of property
     * @param propertyValue value to match on
     * @return matched elements
     */
    private List<RelatedMetadataElement> matchElements(List<RelatedMetadataElement> relatedMetadataElements,
                                                       String                       propertyName,
                                                       int                          propertyValue)
    {
        if ((relatedMetadataElements == null) || (relatedMetadataElements.isEmpty()))
        {
            return relatedMetadataElements;
        }
        else // match on a specific value
        {
            List<RelatedMetadataElement> matchedElements = new ArrayList<>();

            for (RelatedMetadataElement relatedMetadataElement : relatedMetadataElements)
            {
                if (relatedMetadataElement != null)
                {
                    ElementProperties relationshipProperties = relatedMetadataElement.getRelationshipProperties();

                    if (relationshipProperties != null)
                    {
                        PropertyValue relationshipPropertyValue = relationshipProperties.getPropertyValue(propertyName);

                        if (relationshipPropertyValue != null)
                        {
                            if (relationshipPropertyValue.valueAsString().equals(Integer.toString(propertyValue)))
                            {
                                matchedElements.add(relatedMetadataElement);
                            }
                        }
                    }
                }
            }

            return matchedElements;
        }
    }


    /**
     * Return the list of related elements that have a matching property name.
     *
     * @param relatedMetadataElements starting list of elements
     * @param status status of semantic assignment
     * @return matched elements
     */
    private List<RelatedMetadataElement> matchElements(List<RelatedMetadataElement> relatedMetadataElements,
                                                       TermAssignmentStatus status)
    {
        if ((relatedMetadataElements == null) || (relatedMetadataElements.isEmpty()) || (status == null))
        {
            return relatedMetadataElements;
        }
        else // match on a specific value
        {
            List<RelatedMetadataElement> matchedElements = new ArrayList<>();

            for (RelatedMetadataElement relatedMetadataElement : relatedMetadataElements)
            {
                if (relatedMetadataElement != null)
                {
                    ElementProperties relationshipProperties = relatedMetadataElement.getRelationshipProperties();

                    if (relationshipProperties != null)
                    {
                        PropertyValue relationshipPropertyValue = relationshipProperties.getPropertyValue(OpenMetadataProperty.TERM_ASSIGNMENT_STATUS.name);

                        if (relationshipPropertyValue instanceof EnumTypePropertyValue enumTypePropertyValue)
                        {
                            if (enumTypePropertyValue.getSymbolicName().equals(status.name()))
                            {
                                matchedElements.add(relatedMetadataElement);
                            }
                        }
                    }
                }
            }

            return matchedElements;
        }
    }


    /**
     * Retrieve the elements linked via a "SemanticAssignment" relationship to the requested glossary term.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> getSemanticAssignees(String                       userId,
                                                                  String                       glossaryTermGUID,
                                                                  String                       expression,
                                                                  String                       description,
                                                                  TermAssignmentStatus status,
                                                                  boolean                      returnSpecificConfidence,
                                                                  int                          confidence,
                                                                  String                       createdBy,
                                                                  String                       steward,
                                                                  String                       source,
                                                                  QueryOptions                 queryOptions) throws InvalidParameterException,
                                                                                                                    UserNotAuthorizedException,
                                                                                                                    PropertyServerException

    {
        final String methodName = "getSemanticAssignees";

        return this.getSemanticRelationships(userId,
                                             glossaryTermGUID,
                                             2,
                                             expression,
                                             description,
                                             status,
                                             returnSpecificConfidence,
                                             confidence,
                                             createdBy,
                                             steward,
                                             source,
                                             queryOptions,
                                             methodName);
    }


    /**
     * Retrieve the governance definitions linked via a "GovernedBy" relationship to the requested element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getGovernedByDefinitions(String              userId,
                                                                      String              elementGUID,
                                                                      QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                               UserNotAuthorizedException,
                                                                                                               PropertyServerException

    {
        final String methodName = "getGovernedByDefinitions";

        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName,
                                       1,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "GovernedBy" relationship to the requested governance definition.
     *
     * @param userId calling user
     * @param governanceDefinitionGUID unique identifier of the governance definition that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getGovernedElements(String              userId,
                                                                 String              governanceDefinitionGUID,
                                                                 QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException

    {
        final String methodName = "getGovernedElements";

        final String elementGUIDParameterName = "governanceDefinitionGUID";

        propertyHelper.validateGUID(governanceDefinitionGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       governanceDefinitionGUID,
                                       OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName,
                                       2,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "SourceFrom" relationship to the requested element.
     * The elements returned were used to create the requested element.  Typically only one element is returned.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getSourceElements(String              userId,
                                                               String              elementGUID,
                                                               QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException

    {
        final String methodName = "getSourceElements";

        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.SOURCED_FROM_RELATIONSHIP.typeName,
                                       1,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "SourceFrom" relationship to the requested element.
     * The elements returned were created using the requested element as a template.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getElementsSourcedFrom(String              userId,
                                                                    String              elementGUID,
                                                                    QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException

    {
        final String methodName = "getElementsSourcedFrom";

        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.SOURCED_FROM_RELATIONSHIP.typeName,
                                       2,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "ScopedBy" relationship to the requested element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getScopes(String              userId,
                                                       String              elementGUID,
                                                       QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException

    {
        final String methodName = "getScopes";

        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                       1,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "ScopedBy" relationship to the requested scope.
     *
     * @param userId calling user
     * @param scopeGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getScopedElements(String              userId,
                                                               String              scopeGUID,
                                                               QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException

    {
        final String methodName = "getScopes";

        final String elementGUIDParameterName = "scopeGUID";

        propertyHelper.validateGUID(scopeGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       scopeGUID,
                                       OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                       2,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "ResourceList" relationship to the requested element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getResourceList(String              userId,
                                                             String              elementGUID,
                                                             QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException

    {
        final String methodName = "getResourceList";

        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.RESOURCE_LIST_RELATIONSHIP.typeName,
                                       1,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "ResourceList" relationship to the requested resource.
     *
     * @param userId calling user
     * @param resourceGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getSupportedByResource(String              userId,
                                                                    String              resourceGUID,
                                                                    QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException

    {
        final String methodName = "getSupportedByResource";
        final String elementGUIDParameterName = "resourceGUID";

        propertyHelper.validateGUID(resourceGUID, elementGUIDParameterName, methodName);

        return this.getRelatedElements(userId,
                                       resourceGUID,
                                       OpenMetadataType.RESOURCE_LIST_RELATIONSHIP.typeName,
                                       2,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "License" relationship to the requested LicenseType.
     *
     * @param userId calling user
     * @param licenseTypeGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getLicensedElements(String              userId,
                                                             String              licenseTypeGUID,
                                                             QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        final String methodName = "getLicensedElements";
        final String guidParameterName = "licenseTypeGUID";

        propertyHelper.validateGUID(licenseTypeGUID, guidParameterName, methodName);

        return this.getRelatedElements(userId,
                                       licenseTypeGUID,
                                       OpenMetadataType.LICENSE_RELATIONSHIP.typeName,
                                       2,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the LicenseTypes linked via a "License" relationship to the requested element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getLicenses(String       userId,
                                                         String       elementGUID,
                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        final String methodName = "getLicenses";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.LICENSE_RELATIONSHIP.typeName,
                                       1,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the elements linked via a "Certification" relationship to the requested CertificationType.
     *
     * @param userId calling user
     * @param certificationTypeGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getCertifiedElements(String              userId,
                                                                  String              certificationTypeGUID,
                                                                  QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        final String methodName = "getCertifiedElements";

        final String guidParameterName = "certificationTypeGUID";

        propertyHelper.validateGUID(certificationTypeGUID, guidParameterName, methodName);

        return this.getRelatedElements(userId,
                                       certificationTypeGUID,
                                       OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName,
                                       2,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }


    /**
     * Retrieve the CertificationTypes linked via a "Certification" relationship to the requested element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that the returned elements are linked to
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getCertifications(String              userId,
                                                               String              elementGUID,
                                                               QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        final String methodName = "getCertifications";

        final String guidParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        return this.getRelatedElements(userId,
                                       elementGUID,
                                       OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName,
                                       1,
                                       null,
                                       null,
                                       queryOptions,
                                       methodName);
    }



    /**
     * Classify the element (typically a context event, to do or incident report) to indicate the
     * level of impact to the organization that his event is likely to have.
     * The level of impact is expressed by the
     * levelIdentifier property.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setImpactClassification(String                userId,
                                        String                elementGUID,
                                        ImpactProperties      properties,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.IMPACT_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the impact classification from the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearImpactClassification(String                userId,
                                          String                elementGUID,
                                          MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.IMPACT_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify the element (typically an asset) to indicate the level of confidence that the organization
     * has that the data is complete, accurate and up-to-date.  The level of confidence is expressed by the
     * levelIdentifier property.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setConfidenceClassification(String                userId,
                                            String                elementGUID,
                                            ConfidenceProperties  properties,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.CONFIDENCE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the confidence classification from the element.  This normally occurs when the organization has lost track of the level of
     * confidence to assign to the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearConfidenceClassification(String                userId,
                                              String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.CONFIDENCE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify the element (typically an asset) to indicate how critical the element (or associated resource)
     * is to the organization.  The level of criticality is expressed by the levelIdentifier property.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the classification
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setCriticalityClassification(String                userId,
                                             String                elementGUID,
                                             CriticalityProperties properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.CRITICALITY_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the criticality classification from the element.  This normally occurs when the organization has lost track of the level of
     * criticality to assign to the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearCriticalityClassification(String                 userId,
                                               String                 elementGUID,
                                               MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.CRITICALITY_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify the element (typically a data field, schema attribute or glossary term) to indicate the level of confidentiality
     * that any data associated with the element should be given.  If the classification is attached to a glossary term, the level
     * of confidentiality is a suggestion for any element linked to the glossary term via the SemanticAssignment classification.
     * The level of confidence is expressed by the levelIdentifier property.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the classification
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setConfidentialityClassification(String                    userId,
                                                 String                    elementGUID,
                                                 ConfidentialityProperties properties,
                                                 MetadataSourceOptions     metadataSourceOptions) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the confidence classification from the element.  This normally occurs when the organization has lost track of the level of
     * confidentiality to assign to the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearConfidentialityClassification(String                userId,
                                                   String                elementGUID,
                                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify the element (typically an asset) to indicate how long the element (or associated resource)
     * is to be retained by the organization.  The policy to apply to the element/resource is captured by the retentionBasis
     * property.  The dates after which the element/resource is archived and then deleted are specified in the archiveAfter and deleteAfter
     * properties respectively.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the classification
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setRetentionClassification(String                            userId,
                                           String                            elementGUID,
                                           RetentionProperties properties,
                                           MetadataSourceOptions             metadataSourceOptions) throws InvalidParameterException,
                                                                                                           UserNotAuthorizedException,
                                                                                                           PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.RETENTION_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the retention classification from the element.  This normally occurs when the organization has lost track of, or no longer needs to
     * track the retention period to assign to the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearRetentionClassification(String                userId,
                                             String                elementGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.RETENTION_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the governance expectations classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the ownership
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addGovernanceExpectations(String                           userId,
                                           String                           elementGUID,
                                           GovernanceExpectationsProperties properties,
                                           MetadataSourceOptions            metadataSourceOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.GOVERNANCE_EXPECTATIONS_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the governance expectations classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the ownership
     * @param updateOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateGovernanceExpectations(String                           userId,
                                             String                           elementGUID,
                                             GovernanceExpectationsProperties properties,
                                             UpdateOptions                    updateOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.GOVERNANCE_EXPECTATIONS_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the governance expectations classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearGovernanceExpectations(String                userId,
                                            String                elementGUID,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.GOVERNANCE_EXPECTATIONS_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the governance measurements classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addGovernanceMeasurements(String                           userId,
                                           String                           elementGUID,
                                           GovernanceMeasurementsProperties properties,
                                           MetadataSourceOptions            metadataSourceOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.GOVERNANCE_MEASUREMENTS_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the governance measurements classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateGovernanceMeasurements(String                           userId,
                                             String                           elementGUID,
                                             GovernanceMeasurementsProperties properties,
                                             UpdateOptions                    updateOptions) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.GOVERNANCE_MEASUREMENTS_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the governance measurements classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearGovernanceMeasurements(String                userId,
                                            String                elementGUID,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.GOVERNANCE_MEASUREMENTS_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the data scope classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addDataScopeClassification(String                userId,
                                            String                elementGUID,
                                            DataScopeProperties   properties,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.DATA_SCOPE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the data scope classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties details of the ownership
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateDataScopeClassification(String             userId,
                                             String              elementGUID,
                                             DataScopeProperties properties,
                                             UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.DATA_SCOPE_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the data scope classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearDataScopeClassification(String                userId,
                                             String                elementGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.DATA_SCOPE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the superseded classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties why the element is superseded and what replaced it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addSupersededClassification(String                userId,
                                             String                elementGUID,
                                             SupersededProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the superseded classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties why the element is superseded and what replaced it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateSupersededClassification(String             userId,
                                               String              elementGUID,
                                               SupersededProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the superseded classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearSupersededClassification(String                userId,
                                              String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the derived data classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties whether the content can be produced again, its recipe process, the state of the inputs and the cost hint
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addDerivedDataClassification(String                userId,
                                             String                elementGUID,
                                             DerivedDataProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the derived data classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties whether the content can be produced again, its recipe process, the state of the inputs and the cost hint
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateDerivedDataClassification(String             userId,
                                               String              elementGUID,
                                               DerivedDataProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the derived data classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearDerivedDataClassification(String                userId,
                                              String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the sealed classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties when the content was sealed, where its manifest is and what the last verification found
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addSealedClassification(String                userId,
                                             String                elementGUID,
                                             SealedProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.SEALED_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the sealed classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties when the content was sealed, where its manifest is and what the last verification found
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateSealedClassification(String             userId,
                                               String              elementGUID,
                                               SealedProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.SEALED_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the sealed classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearSealedClassification(String                userId,
                                              String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.SEALED_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the content relevance classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param metadataSourceOptions  options to control access to open metadata
     * @param properties the relevance class, the basis for it and the confidence in it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addContentRelevanceClassification(String                userId,
                                             String                elementGUID,
                                             ContentRelevanceProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the content relevance classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param updateOptions  options to control access to open metadata
     * @param properties the relevance class, the basis for it and the confidence in it
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateContentRelevanceClassification(String             userId,
                                               String              elementGUID,
                                               ContentRelevanceProperties properties,
                                               UpdateOptions       updateOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the content relevance classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearContentRelevanceClassification(String                userId,
                                              String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify a process to record statistics about its runs.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the process
     * @param properties details of the run metrics
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void  addRunMetricsClassification(String                userId,
                                             String                elementGUID,
                                             RunMetricsProperties  properties,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.RUN_METRICS_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the run metrics of a process.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the process
     * @param properties details of the run metrics
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void updateRunMetricsClassification(String               userId,
                                               String               elementGUID,
                                               RunMetricsProperties properties,
                                               UpdateOptions        updateOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.RUN_METRICS_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the run metrics from a process.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the process
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void clearRunMetricsClassification(String                userId,
                                              String                elementGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.RUN_METRICS_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an anchor element (typically an asset or digital product) to record the usage activity around it and its anchored elements.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param properties details of the usage activity counts
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void  addUsageActivityClassification(String                  userId,
                                                String                  elementGUID,
                                                UsageActivityProperties properties,
                                                MetadataSourceOptions   metadataSourceOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.USAGE_ACTIVITY_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the usage activity counts of an anchor element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param properties details of the usage activity counts
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void updateUsageActivityClassification(String                  userId,
                                                  String                  elementGUID,
                                                  UsageActivityProperties properties,
                                                  UpdateOptions           updateOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.USAGE_ACTIVITY_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the usage activity counts from an anchor element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void clearUsageActivityClassification(String                  userId,
                                                 String                  elementGUID,
                                                 MetadataSourceOptions   metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.USAGE_ACTIVITY_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to summarize the usage activity around its members.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param properties details of the member popularity profile
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void  addMemberPopularityProfileClassification(String                            userId,
                                                          String                            elementGUID,
                                                          MemberPopularityProfileProperties properties,
                                                          MetadataSourceOptions             metadataSourceOptions) throws InvalidParameterException,
                                                                                                                          UserNotAuthorizedException,
                                                                                                                          PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.MEMBER_POPULARITY_PROFILE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Update the member popularity profile of an element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param properties details of the member popularity profile
     * @param updateOptions provides a structure for the additional options when updating a classification.
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void updateMemberPopularityProfileClassification(String                            userId,
                                                            String                            elementGUID,
                                                            MemberPopularityProfileProperties properties,
                                                            UpdateOptions                     updateOptions) throws InvalidParameterException,
                                                                                                                    UserNotAuthorizedException,
                                                                                                                    PropertyServerException
    {
        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.MEMBER_POPULARITY_PROFILE_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            classificationBuilder.getNewElementProperties(properties, updateOptions));
    }


    /**
     * Remove the member popularity profile from an element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions options to control access to open metadata
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem reported in the open metadata server(s)
     */
    public void clearMemberPopularityProfileClassification(String                            userId,
                                                           String                            elementGUID,
                                                           MetadataSourceOptions             metadataSourceOptions) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.MEMBER_POPULARITY_PROFILE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the security tags for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the security tags
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addSecurityTags(String                 userId,
                                 String                 elementGUID,
                                 SecurityTagsProperties properties,
                                 MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.SECURITY_TAGS_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the security tags classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the security tags need to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearSecurityTags(String                userId,
                                  String                elementGUID,
                                  MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.SECURITY_TAGS_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the accounting codes for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the accounting codes
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addAccountingCodes(String                     userId,
                                    String                     elementGUID,
                                    AccountingCodesProperties properties,
                                    MetadataSourceOptions      metadataSourceOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.ACCOUNTING_CODES_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the accounting codes classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the accounting codes need to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearAccountingCodes(String                userId,
                                     String                elementGUID,
                                     MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.ACCOUNTING_CODES_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the ownership classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the ownership
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void  addOwnership(String                userId,
                              String                elementGUID,
                              OwnershipProperties   properties,
                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the ownership classification from an element.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearOwnership(String                userId,
                               String                elementGUID,
                               MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Add the origin classification for a digital resource.
     *
     * @param userId calling user
     * @param elementGUID element to link it to - its type must inherit from Referenceable.
     * @param properties details of the origin
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addDigitalResourceOrigin(String                          userId,
                                         String                          elementGUID,
                                         DigitalResourceOriginProperties properties,
                                         MetadataSourceOptions              metadataSourceOptions) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.DIGITAL_RESOURCE_ORIGIN_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the origin classification from a digital resource.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearDigitalResourceOrigin(String                userId,
                                           String                elementGUID,
                                           MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.DIGITAL_RESOURCE_ORIGIN_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }



    /**
     * Add the ZoneMembership classification for an element.
     *
     * @param userId calling user
     * @param elementGUID element to link it to
     * @param properties details of the origin
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addZoneMembership(String                   userId,
                                  String                   elementGUID,
                                  ZoneMembershipProperties properties,
                                  MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the ZoneMembership classification from a digital resource.
     *
     * @param userId calling user
     * @param elementGUID element where the classification needs to be removed.
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void clearZoneMembership(String                userId,
                                    String                elementGUID,
                                    MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Create a semantic assignment relationship between a glossary term and an element (normally a schema attribute, data field or asset).
     * This relationship indicates that the data associated with the element meaning matches the description in the glossary term.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that is being assigned to the glossary term
     * @param glossaryTermGUID unique identifier of the glossary term that provides the meaning
     * @param properties properties for the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setupSemanticAssignment(String                       userId,
                                        String                       elementGUID,
                                        String                       glossaryTermGUID,
                                        SemanticAssignmentProperties properties,
                                        MakeAnchorOptions            makeAnchorOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        glossaryTermGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove a semantic assignment relationship between an element and its glossary term.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that is being assigned to the glossary term
     * @param glossaryTermGUID unique identifier of the glossary term that provides the meaning
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearSemanticAssignment(String        userId,
                                        String        elementGUID,
                                        String        glossaryTermGUID,
                                        DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String methodName            = "clearSemanticAssignment";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "glossaryTermGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(glossaryTermGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        glossaryTermGUID,
                                                        deleteOptions);
    }


    /**
     * Link a scope to an element using the ScopedBy relationship.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to link
     * @param scopeGUID identifier of the governance definition to link
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties properties for the relationship
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addScopeToElement(String             userId,
                                  String             elementGUID,
                                  String             scopeGUID,
                                  MakeAnchorOptions  makeAnchorOptions,
                                  ScopedByProperties properties) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String methodName            = "addScopeToElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "scopeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(scopeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        scopeGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove the ScopedBy relationship between a governance definition and an element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to update
     * @param scopeGUID identifier of the governance definition to link
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeScopeFromElement(String        userId,
                                       String        elementGUID,
                                       String        scopeGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        final String methodName            = "removeScopeFromElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "scopeGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(scopeGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        scopeGUID,
                                                        deleteOptions);
    }



    /**
     * Link a glossary term to an element using the SupplementaryProperties relationship.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to link
     * @param glossaryTermGUID identifier of the glossary term to link
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties properties for the relationship
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addSupplementaryPropertiesToElement(String                            userId,
                                                    String                            elementGUID,
                                                    String                            glossaryTermGUID,
                                                    MakeAnchorOptions                 makeAnchorOptions,
                                                    SupplementaryPropertiesProperties properties) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        final String methodName            = "addSupplementaryPropertiesToElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "glossaryTermGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(glossaryTermGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SUPPLEMENTARY_PROPERTIES_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        glossaryTermGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove the SupplementaryProperties relationship between a glossary term and an element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to update
     * @param glossaryTermGUID identifier of the glossary term to link
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeSupplementaryPropertiesFromElement(String        userId,
                                                         String        elementGUID,
                                                         String        glossaryTermGUID,
                                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        final String methodName            = "removeSupplementaryPropertiesFromElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "glossaryTermGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(glossaryTermGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SUPPLEMENTARY_PROPERTIES_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        glossaryTermGUID,
                                                        deleteOptions);
    }


    /**
     * Attach an actor to an element.
     *
     * @param userId                        userId of the user making the request
     * @param elementGUID            unique identifier of the element (project, product, etc.)
     * @param actorGUID unique identifier of the actor
     * @param makeAnchorOptions         options to control access to open metadata
     * @param relationshipProperties        description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void assignActorToElement(String                    userId,
                                     String                    elementGUID,
                                     String                    actorGUID,
                                     MakeAnchorOptions         makeAnchorOptions,
                                     AssignmentScopeProperties relationshipProperties) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName            = "assignActorToElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "actorGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(actorGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                        actorGUID,
                                                        elementGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an actor from an element.
     *
     * @param userId                    userId of the user making the request.
     * @param elementGUID            unique identifier of the element (project, product, etc.)
     * @param actorGUID unique identifier of the actor
     * @param deleteOptions             options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unassignActorFromElement(String        userId,
                                         String        elementGUID,
                                         String        actorGUID,
                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName = "unassignActorFromElement";

        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "actorGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(actorGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                        actorGUID,
                                                        elementGUID,
                                                        deleteOptions);
    }


    /**
     * Link an element to another element using the ResourceList relationship.
     *
     * @param userId calling user
     * @param elementGUID identifier of the governance definition to link
     * @param resourceGUID unique identifier of the metadata element to link
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties properties for the relationship
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addResourceListToElement(String                 userId,
                                         String                 elementGUID,
                                         String                 resourceGUID,
                                         MakeAnchorOptions      makeAnchorOptions,
                                         ResourceListProperties properties) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.RESOURCE_LIST_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        resourceGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove the ResourceList relationship between two elements.
     *
     * @param userId calling user
     * @param elementGUID identifier of the governance definition to link
     * @param resourceGUID unique identifier of the metadata element to update
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeResourceListFromElement(String        userId,
                                              String        elementGUID,
                                              String        resourceGUID,
                                              DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        final String methodName            = "removeResourceListFromElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "resourceGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(resourceGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.RESOURCE_LIST_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        resourceGUID,
                                                        deleteOptions);
    }


    /**
     * Link an element to another element using the MoreInformation relationship.
     *
     * @param userId calling user
     * @param elementGUID identifier of the governance definition to link
     * @param moreInformationGUID unique identifier of the metadata element to link
     * @param makeAnchorOptions  options to control access to open metadata
     * @param properties properties for the relationship
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void addMoreInformationToElement(String                    userId,
                                            String                    elementGUID,
                                            String                    moreInformationGUID,
                                            MakeAnchorOptions         makeAnchorOptions,
                                            MoreInformationProperties properties) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.MORE_INFORMATION_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        moreInformationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove the MoreInformation relationship between two elements.
     *
     * @param userId calling user
     * @param elementGUID identifier of the governance definition to link
     * @param moreInformationGUID unique identifier of the metadata element to update
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void removeMoreInformationFromElement(String        userId,
                                                 String        elementGUID,
                                                 String        moreInformationGUID,
                                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String methodName            = "removeMoreInformationFromElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "moreInformationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(moreInformationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.MORE_INFORMATION_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        moreInformationGUID,
                                                        deleteOptions);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param userId calling user
     * @param uniqueName             unique name for the metadata element
     * @param uniquePropertyName     name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElement getMetadataElementByUniqueName(String     userId,
                                                                  String     uniqueName,
                                                                  String     uniquePropertyName,
                                                                  GetOptions getOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        final String methodName = "getMetadataElementByUniqueName";
        final String elementGUIDParameterName = "uniqueName";

        propertyHelper.validateMandatoryName(uniqueName, elementGUIDParameterName, methodName);

        OpenMetadataElement openMetadataElement = openMetadataClient.getMetadataElementByUniqueName(userId, uniqueName, uniquePropertyName, getOptions);

        return super.convertRootElement(userId, openMetadataElement, new QueryOptions(getOptions), methodName);
    }


    /**
     * Retrieve elements by a value found in one of the properties specified.  The value must match exactly.
     * An open metadata type name may be supplied to restrict the results.
     *
     * @param userId calling user
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param queryOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getElementsByPropertyValue(String       userId,
                                                                    String       propertyValue,
                                                                    List<String> propertyNames,
                                                                    QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        final String methodName = "getElementsByPropertyValue";
        final String propertyValueProperty = "propertyValue";
        final String propertyNamesProperty = "propertyNames";

        propertyHelper.validateObject(propertyValue, propertyValueProperty, methodName);
        propertyHelper.validateObject(propertyNames, propertyNamesProperty, methodName);

        List<OpenMetadataElement> openMetadataElements = openMetadataClient.getMetadataElementsByPropertyValue(userId,
                                                                                                               propertyNames,
                                                                                                               propertyValue,
                                                                                                               queryOptions);

        return super.convertRootElements(userId, openMetadataElements, queryOptions, methodName);
    }


    /**
     * Retrieve elements by a value found in one of the properties specified.  The value must be contained in the
     * properties rather than needing to be an exact match.
     * An open metadata type name may be supplied to restrict the results.
     *
     * @param userId calling user
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param searchOptions multiple options to control the query
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findElementsByPropertyValue(String              userId,
                                                                     String              propertyValue,
                                                                     List<String>        propertyNames,
                                                                     SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                               UserNotAuthorizedException,
                                                                                                               PropertyServerException
    {
        final String methodName = "findElementsByPropertyValue";
        final String propertyValueProperty = "propertyValue";
        final String propertyNamesProperty = "propertyNames";

        propertyHelper.validateObject(propertyValue, propertyValueProperty, methodName);
        propertyHelper.validateObject(propertyNames, propertyNamesProperty, methodName);

        List<OpenMetadataElement> openMetadataElements = openMetadataClient.findMetadataElementsByPropertyValue(userId,
                                                                                                                propertyNames,
                                                                                                                propertyValue,
                                                                                                                searchOptions);

        return super.convertRootElements(userId, openMetadataElements, searchOptions, methodName);
    }


    /**
     * Retrieve the authored elements that match the search string and optional content status.
     *
     * @param userId       calling user
     * @param searchString string to search for
     * @param contentStatusList   optional status list
     * @param suppliedSearchOptions   multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findAuthoredElements(String              userId,
                                                              String              searchString,
                                                              List<ContentStatus> contentStatusList,
                                                              SearchOptions       suppliedSearchOptions) throws InvalidParameterException,
                                                                                                                PropertyServerException,
                                                                                                                UserNotAuthorizedException
    {
        final String methodName = "findAuthoredElements";

        SearchOptions searchOptions = new SearchOptions(suppliedSearchOptions);

        if (searchOptions.getMetadataElementTypeName() == null)
        {
            searchOptions.setMetadataElementTypeName(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = this.findRootElements(userId,
                                                                                   searchString,
                                                                                   searchOptions,
                                                                                   methodName);

        return filterAuthoredElements(openMetadataElements, contentStatusList);
    }


    /**
     * Retrieve the elements that match the category name and status.
     *
     * @param userId     calling user
     * @param category   type to search for
     * @param contentStatusList optional status list
     * @param suppliedQueryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getAuthoredElementsByCategory(String              userId,
                                                                       String              category,
                                                                       List<ContentStatus> contentStatusList,
                                                                       QueryOptions        suppliedQueryOptions) throws InvalidParameterException,
                                                                                                                        PropertyServerException,
                                                                                                                        UserNotAuthorizedException
    {
        final String methodName = "getAuthoredElementsByCategory";

        QueryOptions queryOptions = new QueryOptions(suppliedQueryOptions);

        if (queryOptions.getMetadataElementTypeName() == null)
        {
            queryOptions.setMetadataElementTypeName(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = super.getRootElementsByName(userId,
                                                                                         category,
                                                                                         List.of(OpenMetadataProperty.CATEGORY.name),
                                                                                         suppliedQueryOptions,
                                                                                         methodName);

        return filterAuthoredElements(openMetadataElements, contentStatusList);
    }


    /**
     * Filter authored elements by content status.
     *
     * @param openMetadataRootElements retrieved elements
     * @param contentStatusList           optional  status
     * @return list of process elements
     */
    private List<OpenMetadataRootElement> filterAuthoredElements(List<OpenMetadataRootElement> openMetadataRootElements,
                                                                 List<ContentStatus>           contentStatusList)
    {
        if (openMetadataRootElements != null)
        {
            List<OpenMetadataRootElement> rootElements = new ArrayList<>();

            for (OpenMetadataRootElement openMetadataRootElement : openMetadataRootElements)
            {
                if ((openMetadataRootElement != null) &&
                        (openMetadataRootElement.getProperties() instanceof AuthoredReferenceableProperties authoredReferenceableProperties))
                {
                    if ((contentStatusList == null) || (contentStatusList.isEmpty()))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                    else if ((authoredReferenceableProperties.getContentStatus() != null) && (contentStatusList.contains(authoredReferenceableProperties.getContentStatus())))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                }
            }

            return rootElements;
        }

        return null;
    }


    /**
     * Retrieve elements with the requested classification name and with the requested a value
     * found in one of the classification's properties specified.  The value must match exactly.
     * An open metadata type name may be supplied to restrict the types of elements returned.
     *
     * @param userId calling user
     * @param classificationName name of classification
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param queryOptions multiple options to control the query
     * @param methodName calling method
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getElementsByClassification(String              userId,
                                                                     String              classificationName,
                                                                     String              propertyValue,
                                                                     List<String>        propertyNames,
                                                                     QueryOptions        queryOptions,
                                                                     String              methodName) throws InvalidParameterException,
                                                                                                            UserNotAuthorizedException,
                                                                                                            PropertyServerException
    {
        final String classificationNameProperty = "classificationName";
        final String propertyValueProperty = "propertyValue";
        final String propertyNamesProperty = "propertyNames";

        propertyHelper.validateMandatoryName(classificationName, classificationNameProperty, methodName);
        propertyHelper.validateObject(propertyValue, propertyValueProperty, methodName);
        propertyHelper.validateObject(propertyNames, propertyNamesProperty, methodName);

        List<OpenMetadataElement> elements = openMetadataClient.getMetadataElementsByClassificationPropertyValue(userId,
                                                                                                                 classificationName,
                                                                                                                 propertyNames,
                                                                                                                 propertyValue,
                                                                                                                 queryOptions);

        return super.convertRootElements(userId, elements, queryOptions, methodName);
    }


    /**
     * Retrieve elements with the requested classification name and with the requested a value found in
     * one of the classification's properties specified.  The value must be contained in the
     * properties rather than needing to be an exact match.
     * An open metadata type name may be supplied to restrict the results.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> findElementsByClassificationWithPropertyValue(String        userId,
                                                                                       String        classificationName,
                                                                                       String        propertyValue,
                                                                                       List<String>  propertyNames,
                                                                                       SearchOptions searchOptions) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        final String methodName = "findElementsByClassificationWithPropertyValue";

        final String classificationNameProperty = "classificationName";
        final String propertyValueProperty = "propertyValue";

        propertyHelper.validateMandatoryName(classificationName, classificationNameProperty, methodName);
        propertyHelper.validateObject(propertyValue, propertyValueProperty, methodName);

        List<OpenMetadataElement> openMetadataElements = openMetadataClient.findMetadataElementsByClassificationPropertyValue(userId,
                                                                                                                              classificationName,
                                                                                                                              propertyNames,
                                                                                                                              propertyValue,
                                                                                                                              searchOptions);

        return super.convertRootElements(userId, openMetadataElements, searchOptions, methodName);
    }


    /**
     * Retrieve elements linked via the requested relationship type name and with the requested value
     * found in one of the relationship's properties specified.  The value must match exactly.
     * An open metadata type name may be supplied to restrict the types of elements returned.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the starting element
     * @param relationshipTypeName name of relationship
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param queryOptions multiple options to control the query
     * @param methodName    calling method
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getRelatedElements(String              userId,
                                                            String              elementGUID,
                                                            String              relationshipTypeName,
                                                            int                 startingAtEnd,
                                                            String              propertyValue,
                                                            List<String>        propertyNames,
                                                            QueryOptions        queryOptions,
                                                            String              methodName) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        RelatedMetadataElementList relatedMetadataElements = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                           elementGUID,
                                                                                                           startingAtEnd,
                                                                                                           relationshipTypeName,
                                                                                                           queryOptions);

        if ((relatedMetadataElements != null) && (relatedMetadataElements.getElementList() != null))
        {
            List<RelatedMetadataElement> matchedElements = new ArrayList<>();

            for (RelatedMetadataElement relatedMetadataElement : relatedMetadataElements.getElementList())
            {
                if (relatedMetadataElement != null)
                {
                    if ((queryOptions == null) || (queryOptions.getMetadataElementTypeName() == null) || (propertyHelper.isTypeOf(relatedMetadataElement.getElement(), queryOptions.getMetadataElementTypeName())))
                    {
                        if (propertyValue == null)
                        {
                            matchedElements.add(relatedMetadataElement);
                        }
                        else // match on a specific value
                        {
                            ElementProperties relationshipProperties = relatedMetadataElement.getRelationshipProperties();

                            if (relationshipProperties != null)
                            {
                                if (propertyNames != null)
                                {
                                    for (String propertyName : propertyNames)
                                    {
                                        if (propertyName != null)
                                        {
                                            PropertyValue relationshipPropertyValue = relationshipProperties.getPropertyValue(propertyName);

                                            if (relationshipPropertyValue != null)
                                            {
                                                if (relationshipPropertyValue.valueAsString().equals(propertyValue))
                                                {
                                                    matchedElements.add(relatedMetadataElement);
                                                    break;
                                                }
                                            }
                                        }
                                    }
                                }
                                else // match on any value
                                {
                                    for (PropertyValue relationshipPropertyValue : relationshipProperties.getPropertyValueMap().values())
                                    {
                                        if (relationshipPropertyValue != null)
                                        {
                                            if (relationshipPropertyValue.valueAsString().equals(propertyValue))
                                            {
                                                matchedElements.add(relatedMetadataElement);
                                                break;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            return super.convertRelatedRootElements(userId, matchedElements, queryOptions, methodName);
        }

        return null;
    }


    /**
     * Retrieve elements linked via the requested relationship type name and with the relationship's properties
     * specified.  The value must be contained in one of the properties specified (or any property if no property names are specified).
     * An open metadata type name may be supplied to restrict the linked elements that are matched.
     *
     * @param userId calling user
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
    public List<OpenMetadataRootElement> findRelatedElementsWithPropertyValue(String              userId,
                                                                              String              elementGUID,
                                                                              String              relationshipTypeName,
                                                                              int                 startingAtEnd,
                                                                              String              propertyValue,
                                                                              List<String>        propertyNames,
                                                                              SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        final String methodName = "findRelatedElementsWithPropertyValue";
        final String propertyValueProperty = "propertyValue";

        propertyHelper.validateObject(propertyValue, propertyValueProperty, methodName);

        RelatedMetadataElementList relatedMetadataElements = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                           elementGUID,
                                                                                                           startingAtEnd,
                                                                                                           relationshipTypeName,
                                                                                                           searchOptions);

        if ((relatedMetadataElements != null) && (relatedMetadataElements.getElementList() != null))
        {
            List<RelatedMetadataElement> matchedElements = new ArrayList<>();

            for (RelatedMetadataElement relatedMetadataElement : relatedMetadataElements.getElementList())
            {
                if (relatedMetadataElement != null)
                {
                    if ((searchOptions == null) || (searchOptions.getMetadataElementTypeName() == null) || (propertyHelper.isTypeOf(relatedMetadataElement.getElement(), searchOptions.getMetadataElementTypeName())))
                    {
                        ElementProperties relationshipProperties = relatedMetadataElement.getRelationshipProperties();

                        if (relationshipProperties != null)
                        {
                            if (propertyNames != null)
                            {
                                for (String propertyName : propertyNames)
                                {
                                    if (propertyName != null)
                                    {
                                        PropertyValue relationshipPropertyValue = relationshipProperties.getPropertyValue(propertyName);

                                        if (relationshipPropertyValue != null)
                                        {
                                            if (relationshipPropertyValue.valueAsString().contains(propertyValue))
                                            {
                                                matchedElements.add(relatedMetadataElement);
                                                break;
                                            }
                                        }
                                    }
                                }
                            }
                            else
                            {
                                for (PropertyValue relationshipPropertyValue : relationshipProperties.getPropertyValueMap().values())
                                {
                                    if (relationshipPropertyValue != null)
                                    {
                                        if (relationshipPropertyValue.valueAsString().contains(propertyValue))
                                        {
                                            matchedElements.add(relatedMetadataElement);
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            return super.convertRelatedRootElements(userId, matchedElements, searchOptions, methodName);
        }

        return null;
    }


    /**
     * Retrieve relationships of the requested relationship type name and with the requested a value found in
     * one of the relationship's properties specified.  The value must match exactly.
     *
     * @param userId calling user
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
    public MetadataRelationshipSummaryList   getRelationships(String              userId,
                                                              String              relationshipTypeName,
                                                              String              propertyValue,
                                                              List<String>        propertyNames,
                                                              QueryOptions        queryOptions,
                                                              String              methodName) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        return this.getRelationships(userId,
                                     relationshipTypeName,
                                     propertyValue,
                                     propertyNames,
                                     null,
                                     null,
                                     null,
                                     null,
                                     null,
                                     queryOptions,
                                     methodName);
    }


    /**
     * Retrieve relationships of the requested relationship type name, optionally constrained by the entities
     * at their ends, and with the requested value found in one of the relationship's properties specified.
     * The value must match exactly.
     * <br>
     * Each end may be constrained by the entities allowed there, by the type of entity allowed there, by
     * both, or by neither.  An end that carries no criteria is not asked about and takes no part in the
     * match criteria decision.
     *
     * @param userId calling user
     * @param relationshipTypeName name of relationship
     * @param propertyValue value to search for
     * @param propertyNames which properties to look in
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to - subtypes
     *                           of the named type match too
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to - subtypes
     *                           of the named type match too
     * @param endMatchCriteria criteria for matching the ends of the relationships
     * @param queryOptions multiple options to control the query
     * @param methodName  calling method
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public MetadataRelationshipSummaryList   getRelationships(String              userId,
                                                              String              relationshipTypeName,
                                                              String              propertyValue,
                                                              List<String>        propertyNames,
                                                              List<String>        end1EntityGUIDs,
                                                              String              end1EntityTypeName,
                                                              List<String>        end2EntityGUIDs,
                                                              String              end2EntityTypeName,
                                                              EndMatchCriteria    endMatchCriteria,
                                                              QueryOptions        queryOptions,
                                                              String              methodName) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        SearchOptions searchOptions = new SearchOptions(queryOptions);

        searchOptions.setStartsWith(true);
        searchOptions.setEndsWith(true);
        searchOptions.setIgnoreCase(false);

        OpenMetadataRelationshipList relationshipList = openMetadataClient.findRelationshipsBetweenMetadataElements(userId,
                                                                                                                    relationshipTypeName,
                                                                                                                    null,
                                                                                                                    end1EntityGUIDs,
                                                                                                                    end1EntityTypeName,
                                                                                                                    end2EntityGUIDs,
                                                                                                                    end2EntityTypeName,
                                                                                                                    endMatchCriteria,
                                                                                                                    propertyHelper.getSearchPropertiesByName(propertyNames, propertyValue, searchOptions),
                                                                                                                    queryOptions);

        if (relationshipList != null)
        {
            MetadataRelationshipSummaryList summaryList = new MetadataRelationshipSummaryList();

            summaryList.setElementList(metadataRelationshipSummaryConverter.getNewBeans(MetadataRelationshipSummary.class,
                                                                                        relationshipList,
                                                                                        methodName));

            summaryList.setMermaidGraph(relationshipList.getMermaidGraph());

            return summaryList;
        }

        return null;
    }


    /**
     * Retrieve relationships of the requested relationship type name and with the requested a value found in one of
     * the relationship's properties specified.  The value must only be contained in the properties rather than
     * needing to be an exact match.
     *
     * @param userId calling user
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
    public MetadataRelationshipSummaryList findRelationshipsWithPropertyValue(String              userId,
                                                                              String              relationshipTypeName,
                                                                              String              propertyValue,
                                                                              List<String>        propertyNames,
                                                                              SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                                        UserNotAuthorizedException,
                                                                                                                        PropertyServerException
    {
        final String methodName = "findRelationshipsWithPropertyValue";

        OpenMetadataRelationshipList relationshipList = openMetadataClient.findRelationshipsBetweenMetadataElements(userId,
                                                                                                                    relationshipTypeName,
                                                                                                                    null,
                                                                                                                    null,
                                                                                                                    null,
                                                                                                                    null,
                                                                                                                    propertyHelper.getSearchPropertiesByName(propertyNames, propertyValue, searchOptions),
                                                                                                                    searchOptions);

        if (relationshipList != null)
        {
            MetadataRelationshipSummaryList summaryList = new MetadataRelationshipSummaryList();

            summaryList.setElementList(metadataRelationshipSummaryConverter.getNewBeans(MetadataRelationshipSummary.class,
                                                                                        relationshipList,
                                                                                        methodName));

            summaryList.setMermaidGraph(relationshipList.getMermaidGraph());

            return summaryList;
        }

        return null;
    }


    /**
     * Retrieve the header for the instance identified by the supplied unique identifier.
     * It may be an element (entity) or a relationship between elements.
     *
     * @param userId  name of the server instance to connect to
     * @param guid identifier to use in the lookup
     * @param getOptions multiple options to control the query
     *
     * @return list of matching elements or
     *  InvalidParameterException  one of the parameters is invalid
     *  UserNotAuthorizedException the user is not authorized to issue this request
     *  PropertyServerException    a problem reported in the open metadata server(s)
     */
    public ElementHeader retrieveInstanceForGUID(String     userId,
                                                 String     guid,
                                                 GetOptions getOptions) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        try
        {
            OpenMetadataElement openMetadataElement = openMetadataClient.getMetadataElementByGUID(userId, guid, getOptions);

            if (openMetadataElement != null)
            {
                return propertyHelper.getElementHeader(openMetadataElement);
            }
        }
        catch (InvalidParameterException notFound)
        {
            OpenMetadataRelationship openMetadataRelationship = openMetadataClient.getRelationshipByGUID(userId, guid, getOptions);

            if (openMetadataRelationship != null)
            {
                return propertyHelper.getElementHeader(openMetadataRelationship, openMetadataRelationship.getRelationshipGUID(), null);
            }
        }

        return null;
    }

    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param userId calling user
     * @param elementGUID unique identifier for the metadata element
     * @param getOptions multiple options to control the query
     *
     * @return metadata element properties
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public OpenMetadataRootElement getRootElementByGUID(String     userId,
                                                        String     elementGUID,
                                                        GetOptions getOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        final String methodName = "getRootElementByGUID";
        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        OpenMetadataElement openMetadataElement = openMetadataClient.getMetadataElementByGUID(userId,
                                                                                              elementGUID,
                                                                                              getOptions);

        return super.convertRootElement(userId, openMetadataElement, new QueryOptions(getOptions), methodName);
    }


    /**
     * Retrieve the unique identifier of a metadata element using its unique name (typically the qualified name).
     *
     * @param userId calling user
     * @param uniqueName             unique name for the metadata element
     * @param uniquePropertyName     name of property name to test in the open metadata element - if null "qualifiedName" is used
     * @param getOptions multiple options to control the query
     *
     * @return metadata element unique identifier (guid)
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public String getRootElementGUIDByUniqueName(String     userId,
                                                 String     uniqueName,
                                                 String     uniquePropertyName,
                                                 GetOptions getOptions) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return openMetadataClient.getMetadataElementGUIDByUniqueName(userId, uniqueName, uniquePropertyName, getOptions);
    }


    /**
     * Retrieve elements of the requested type name.
     *
     * @param userId calling user
     * @param queryOptions details of the search
     *
     * @return list of element summaries
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> getRootElementsByType(String       userId,
                                                               QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        final String methodName = "getRootElementsByType";

        List<OpenMetadataElement> openMetadataElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 null,
                                                                                                 queryOptions);;

        return super.convertRootElements(userId, openMetadataElements, queryOptions, methodName);
    }



    /**
     * Retrieve elements of the requested type name.
     *
     * @param userId calling user
     * @param searchProperties Optional list of entity property conditions to match.
     * @param matchClassifications Optional list of classifications to match.
     * @param queryOptions multiple options to control the query
     *
     * @return list of root elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findRootElements(String                userId,
                                                          SearchProperties      searchProperties,
                                                          SearchClassifications matchClassifications,
                                                          QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        final String methodName = "findElements";

        List<OpenMetadataElement> openMetadataElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 searchProperties,
                                                                                                 matchClassifications,
                                                                                                 queryOptions);;

        return super.convertRootElements(userId, openMetadataElements, queryOptions, methodName);
    }


    /**
     * Retrieve relationships of the requested relationship type name.
     *
     * @param userId calling user
     * @param relationshipTypeName name of relationship
     * @param queryOptions search options
     *
     * @return list of related elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<MetadataRelationshipSummary> getRelationships(String         userId,
                                                              String         relationshipTypeName,
                                                              QueryOptions   queryOptions) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String methodName = "getRelationships";

        OpenMetadataRelationshipList openMetadataRelationships = openMetadataClient.findRelationshipsBetweenMetadataElements(userId,
                                                                                                                             relationshipTypeName,
                                                                                                                             null,
                                                                                                                             null,
                                                                                                                             null,
                                                                                                                             null,
                                                                                                                             null,
                                                                                                                             queryOptions);

        if (openMetadataRelationships != null)
        {
            return metadataRelationshipSummaryConverter.getNewBeans(MetadataRelationshipSummary.class,
                                                                    openMetadataRelationships,
                                                                    methodName);
        }

        return null;
    }


    /**
     * Retrieve the relationship using its unique identifier.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier for the relationship
     * @param getOptions multiple options to control the query
     *
     * @return relationship properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public  MetadataRelationshipSummary getRelationshipSummaryByGUID(String     userId,
                                                                     String     relationshipGUID,
                                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        final String methodName = "getRelationshipSummaryByGUID";

        OpenMetadataRelationship relationship = openMetadataClient.getRelationshipByGUID(userId, relationshipGUID, getOptions);

        if (relationship != null)
        {
            return metadataRelationshipSummaryConverter.getNewRelatedMetadataElementsBean(MetadataRelationshipSummary.class,
                                                                                          relationship,
                                                                                          methodName);
        }

        return null;
    }



    /**
     * Classify the element with the ConsolidatedDuplicate classification
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setConsolidatedDuplicateClassification(String                          userId,
                                                       String                          elementGUID,
                                                       ConsolidatedDuplicateProperties properties,
                                                       MetadataSourceOptions           metadataSourceOptions) throws InvalidParameterException,
                                                                                                                     UserNotAuthorizedException,
                                                                                                                     PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.CONSOLIDATED_DUPLICATE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the ConsolidatedDuplicate classification from the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearConsolidatedDuplicateClassification(String                userId,
                                                         String                elementGUID,
                                                         MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.CONSOLIDATED_DUPLICATE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }



    /**
     * Create a ConsolidatedDuplicateLink relationship between an element and one of the source elements of its properties.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that was created with the values from a number of duplicate elements
     * @param sourceElementGUID unique identifier of one of the source elements
     * @param properties properties for the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void linkConsolidatedDuplicateToSourceElement(String                              userId,
                                                         String                              elementGUID,
                                                         String                              sourceElementGUID,
                                                         ConsolidatedDuplicateLinkProperties properties,
                                                         MakeAnchorOptions                   makeAnchorOptions) throws InvalidParameterException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       PropertyServerException
    {
        /*
         * The ends follow the type: end 1 is the consolidatedDuplicateOrigin - one of the detected duplicates
         * that supplied the properties - and end 2 is the consolidatedDuplicateResult, the element built from
         * them.  The deduplication processing looks for the consolidated element at end 2, so a link built
         * the other way round is never found and the duplicates go on being returned separately.
         */
        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.CONSOLIDATED_DUPLICATE_LINK.typeName,
                                                        sourceElementGUID,
                                                        elementGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove a ConsolidatedDuplicateLink relationship between an element and one of its source elements.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element that was created with the values from a number of duplicate elements
     * @param sourceElementGUID unique identifier of one of the source elements
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void unlinkConsolidatedDuplicateFromSourceElement(String        userId,
                                                             String        elementGUID,
                                                             String        sourceElementGUID,
                                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        final String methodName            = "unlinkConsolidatedDuplicateFromSourceElement";
        final String end1GUIDParameterName = "sourceElementGUID";
        final String end2GUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(sourceElementGUID, end2GUIDParameterName, methodName);

        /*
         * The ends match linkConsolidatedDuplicateToSourceElement: the source element is at end 1 and the
         * consolidated result at end 2.
         */
        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.CONSOLIDATED_DUPLICATE_LINK.typeName,
                                                        sourceElementGUID,
                                                        elementGUID,
                                                        deleteOptions);
    }


    /**
     * Classify the element to indicate that there are other elements representing the same concept.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to classify
     * @param properties details of the classification
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void setKnownDuplicateClassification(String                   userId,
                                                String                   elementGUID,
                                                KnownDuplicateProperties properties,
                                                MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the KnownDuplicate classification from the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the metadata element to declassify
     * @param metadataSourceOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void clearKnownDuplicateClassification(String                userId,
                                                  String                elementGUID,
                                                  MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }



    /**
     * Link two elements that represent the same concept.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param peerDuplicateGUID unique identifier of the peer duplicate
     * @param properties properties for the relationship
     * @param makeAnchorOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void linkElementsAsPeerDuplicates(String                      userId,
                                             String                      elementGUID,
                                             String                      peerDuplicateGUID,
                                             PeerDuplicateLinkProperties properties,
                                             MakeAnchorOptions           makeAnchorOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PEER_DUPLICATE_LINK.typeName,
                                                        elementGUID,
                                                        peerDuplicateGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(properties, makeAnchorOptions));
    }


    /**
     * Remove a PeerDuplicateLink relationship between two elements.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param peerDuplicateGUID unique identifier of the peer duplicate
     * @param deleteOptions  options to control access to open metadata
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public void unlinkElementsAsPeerDuplicates(String        userId,
                                               String        elementGUID,
                                               String        peerDuplicateGUID,
                                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String methodName            = "clearSemanticAssignment";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "peerDuplicateGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(peerDuplicateGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PEER_DUPLICATE_LINK.typeName,
                                                        elementGUID,
                                                        peerDuplicateGUID,
                                                        deleteOptions);
    }


    /*
     * =====================================================================================================================
     * Cross-cutting element classifications
     */


    /**
     * Classify an element to say that its description is incomplete.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsIncomplete(String                 userId,
                                       String                 elementGUID,
                                       IncompleteProperties   properties,
                                       MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName        = "setElementAsIncomplete";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.INCOMPLETE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the incomplete designation from an element.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsIncomplete(String                userId,
                                         String                elementGUID,
                                         MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsIncomplete";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.INCOMPLETE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to say that it is a promise to deliver a real-world digital resource/artifact.
     * Once classified, the element is only returned to lineage requests (forLineage=true).
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsPromise(String                 userId,
                                    String                 elementGUID,
                                    PromiseProperties      properties,
                                    MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        final String methodName        = "setElementAsPromise";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.PROMISE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the promise designation from an element - typically because the real-world digital resource/artifact
     * has now been delivered.  The element is then visible to ordinary (non-lineage) requests again.  Since the
     * classified element is only visible to lineage requests, the supplied options must have forLineage set.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsPromise(String                userId,
                                      String                elementGUID,
                                      MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsPromise";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.PROMISE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to say that it identifies an object.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsObjectIdentifier(String                      userId,
                                             String                      elementGUID,
                                             ObjectIdentifierProperties  properties,
                                             MetadataSourceOptions       metadataSourceOptions) throws InvalidParameterException,
                                                                                                       PropertyServerException,
                                                                                                       UserNotAuthorizedException
    {
        final String methodName        = "setElementAsObjectIdentifier";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.OBJECT_IDENTIFIER_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the object identifier designation from an element.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsObjectIdentifier(String                userId,
                                               String                elementGUID,
                                               MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsObjectIdentifier";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.OBJECT_IDENTIFIER_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to say that it contains reference data.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsReferenceData(String                   userId,
                                          String                   elementGUID,
                                          ReferenceDataProperties  properties,
                                          MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        final String methodName        = "setElementAsReferenceData";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.REFERENCE_DATA_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the reference data designation from an element.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsReferenceData(String                userId,
                                            String                elementGUID,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsReferenceData";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.REFERENCE_DATA_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to say that the resource it describes can move location.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsMobileResource(String                    userId,
                                           String                    elementGUID,
                                           MobileResourceProperties  properties,
                                           MetadataSourceOptions     metadataSourceOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "setElementAsMobileResource";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.MOBILE_RESOURCE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the mobile resource designation from an element.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsMobileResource(String                userId,
                                             String                elementGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsMobileResource";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.MOBILE_RESOURCE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to say that it describes metadata about instances rather than the instances themselves.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsInstanceMetadata(String                      userId,
                                             String                      elementGUID,
                                             InstanceMetadataProperties  properties,
                                             MetadataSourceOptions       metadataSourceOptions) throws InvalidParameterException,
                                                                                                       PropertyServerException,
                                                                                                       UserNotAuthorizedException
    {
        final String methodName        = "setElementAsInstanceMetadata";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.INSTANCE_METADATA_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the instance metadata designation from an element.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsInstanceMetadata(String                userId,
                                               String                elementGUID,
                                               MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsInstanceMetadata";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.INSTANCE_METADATA_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an element to say that it is an instance of an element in a metadata model.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setElementAsMetamodelInstance(String                       userId,
                                              String                       elementGUID,
                                              MetamodelInstanceProperties  properties,
                                              MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        final String methodName        = "setElementAsMetamodelInstance";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          elementGUID,
                                                          OpenMetadataType.METAMODEL_INSTANCE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the metamodel instance designation from an element.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearElementAsMetamodelInstance(String                userId,
                                                String                elementGUID,
                                                MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        final String methodName        = "clearElementAsMetamodelInstance";
        final String guidParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            elementGUID,
                                                            OpenMetadataType.METAMODEL_INSTANCE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }
}
