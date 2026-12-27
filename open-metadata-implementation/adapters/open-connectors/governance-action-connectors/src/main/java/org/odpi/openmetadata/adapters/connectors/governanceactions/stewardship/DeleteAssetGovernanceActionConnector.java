/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.List;

/**
 * DeleteAssetGovernanceActionConnector deleted an asset and passes its GUID as an action target for follow on work.
 */
public class DeleteAssetGovernanceActionConnector extends GeneralGovernanceActionService
{
    /**
     * Default constructor
     */
    public DeleteAssetGovernanceActionConnector()
    {
    }


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
     * This is a standard method from the Open Connector Framework (OCF) so
     * be sure to call super.start() at the start of your overriding version.
     *
     * @throws ConnectorCheckedException a problem within the governance action service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String methodName = "start";

        super.start();

        try
        {
            List<String>              outputGuards        = new ArrayList<>();
            CompletionStatus          completionStatus;
            AuditLogMessageDefinition messageDefinition;
            String                    templateGUID;

            templateGUID = getProperty(ManageAssetRequestParameter.TEMPLATE_GUID.getName(), null);

            if (templateGUID == null)
            {
                messageDefinition = GovernanceActionConnectorsAuditCode.NO_TEMPLATE_GUID.getMessageDefinition(governanceServiceName);
                outputGuards.add(ManageAssetGuard.MISSING_TEMPLATE.getName());
                completionStatus = ManageAssetGuard.MISSING_TEMPLATE.getCompletionStatus();
            }
            else
            {
                String assetGUID = governanceContext.getOpenMetadataStore().getMetadataElementFromTemplate(null,
                                                                                                            null,
                                                                                                            true,
                                                                                                            null,
                                                                                                            null,
                                                                                                            null,
                                                                                                            templateGUID,
                                                                                                            null,
                                                                                                            null,
                                                                                                            governanceContext.getRequestParameters(),
                                                                                                            null,
                                                                                                            null,
                                                                                                            null,
                                                                                                            true);

                OpenMetadataElement assetElement = governanceContext.getOpenMetadataStore().getMetadataElementByGUID(assetGUID);

                messageDefinition = GovernanceActionConnectorsAuditCode.NEW_ASSET_DELETED.getMessageDefinition(governanceServiceName,
                                                                                                               assetElement.getType().getTypeName(),
                                                                                                               propertyHelper.getStringProperty(governanceServiceName,
                                                                                                                                                OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                                                                assetElement.getElementProperties(),
                                                                                                                                                methodName),
                                                                                                               assetGUID);

                /*
                 * The delete is made on behalf of the metadata collection that an integration connector keeps
                 * for the asset.  A catalog target processor records what it synchronizes from the asset under
                 * that collection, as an external source, and anchors those elements to the asset; a cascaded
                 * delete that does not name the source is refused permission to remove them - so the asset
                 * could not be deleted at all once it had been synchronized.  An asset with no metadata
                 * collection is deleted on behalf of its home metadata collection or, if it is from the local
                 * cohort, the home metadata collection of the elements from an external source that are catalogued
                 * beneath it - for example, the schemas of a server's databases.
                 */
                DeleteOptions deleteOptions = new DeleteOptions(governanceContext.getOpenMetadataStore().getDeleteOptions(true));

                OpenMetadataElement metadataCollection = this.getMetadataCollection(assetElement.getElementGUID());

                if (metadataCollection != null)
                {
                    deleteOptions.setExternalSourceGUID(propertyHelper.getStringProperty(governanceServiceName,
                                                                                         OpenMetadataProperty.MANAGED_METADATA_COLLECTION_ID.name,
                                                                                         metadataCollection.getElementProperties(),
                                                                                         methodName));
                    deleteOptions.setExternalSourceName(propertyHelper.getStringProperty(governanceServiceName,
                                                                                         OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                         metadataCollection.getElementProperties(),
                                                                                         methodName));
                }
                else if ((assetElement.getOrigin() != null) &&
                         (assetElement.getOrigin().getOriginCategory() == ElementOriginCategory.EXTERNAL_SOURCE))
                {
                    deleteOptions.setExternalSourceGUID(assetElement.getOrigin().getHomeMetadataCollectionId());
                    deleteOptions.setExternalSourceName(assetElement.getOrigin().getHomeMetadataCollectionName());

                    this.deleteOtherSourcesElements(assetElement.getElementGUID(), deleteOptions);
                }
                else
                {
                    this.deleteOtherSourcesElements(assetElement.getElementGUID(), deleteOptions);
                }

                governanceContext.getOpenMetadataStore().deleteMetadataElementInStore(assetElement.getElementGUID(), deleteOptions);

                completionStatus = ManageAssetGuard.DELETE_COMPLETE.getCompletionStatus();
                outputGuards.add(ManageAssetGuard.DELETE_COMPLETE.getName());
            }

            logRecord(methodName, messageDefinition);

            governanceContext.recordCompletionStatus(completionStatus, outputGuards, null, null, messageDefinition);
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(GovernanceActionConnectorsErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                              error.getClass().getName(),
                                                                                                                              error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Return the metadata collection that an integration connector keeps for an asset, if there is one.  It is
     * reached through the asset's inventory catalog capability, which uses the collection as an asset - the
     * arrangement CatalogTargetProcessorBase.setUpMetadataSource creates.
     *
     * @param assetGUID unique identifier of the asset
     * @return metadata collection element, or null
     * @throws InvalidParameterException invalid parameter
     * @throws UserNotAuthorizedException the service is no longer active
     * @throws PropertyServerException repository error
     */
    private OpenMetadataElement getMetadataCollection(String assetGUID) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        RelatedMetadataElementList capabilities = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(assetGUID,
                                                                                                                      0,
                                                                                                                      OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName,
                                                                                                                      0,
                                                                                                                      0);

        if ((capabilities != null) && (capabilities.getElementList() != null))
        {
            for (RelatedMetadataElement capability : capabilities.getElementList())
            {
                if ((capability != null) && (capability.getElement() != null) &&
                    (propertyHelper.isTypeOf(capability.getElement(), OpenMetadataType.INVENTORY_CATALOG.typeName)))
                {
                    RelatedMetadataElementList consumedAssets = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(capability.getElement().getElementGUID(),
                                                                                                                                    0,
                                                                                                                                    OpenMetadataType.CAPABILITY_ASSET_USE_RELATIONSHIP.typeName,
                                                                                                                                    0,
                                                                                                                                    0);

                    if ((consumedAssets != null) && (consumedAssets.getElementList() != null))
                    {
                        for (RelatedMetadataElement consumedAsset : consumedAssets.getElementList())
                        {
                            if ((consumedAsset != null) && (consumedAsset.getElement() != null) &&
                                (propertyHelper.isTypeOf(consumedAsset.getElement(), OpenMetadataType.METADATA_COLLECTION.typeName)))
                            {
                                return consumedAsset.getElement();
                            }
                        }
                    }
                }
            }
        }

        return null;
    }


    /**
     * Prepare for a cascaded delete of an asset that has elements from external sources anchored beneath it.  Such
     * an element can only be deleted by a request that names its home metadata collection as the external source, and a
     * request can only name one.  If the delete options do not name one yet, they are given the first that is found.
     * Elements with any other home metadata collection are deleted here, by a request that names it.
     * <br>
     * The LOOK_FOR_LINEAGE delete method is resolved for each request, from the lineage of the element it names.  The
     * schemas of a database have lineage to it, so on their own they would be archived, and the asset's delete then fails
     * because it is not able to see them.  When there is more than one request, they all use the method that is right for
     * the asset.
     * <br>
     * Elements with the Memento or Promise classification are only deleted if the delete options set forLineage.  If not,
     * they are kept and only their relationship to the element being deleted is removed.  That also needs a request that
     * names their home metadata collection.
     *
     * @param assetGUID unique identifier of the asset that is to be deleted
     * @param deleteOptions options for deleting the asset - updated with the external source to use
     * @throws InvalidParameterException invalid parameter
     * @throws UserNotAuthorizedException the service is no longer active, or is not permitted to delete an element
     * @throws PropertyServerException repository error
     */
    private void deleteOtherSourcesElements(String        assetGUID,
                                            DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                UserNotAuthorizedException,
                                                                                PropertyServerException
    {
        for (RelatedMetadataElement relatedElement : this.getExternalElements(assetGUID))
        {
            OpenMetadataElement externalElement = relatedElement.getElement();
            String externalSourceGUID = externalElement.getOrigin().getHomeMetadataCollectionId();
            String externalSourceName = externalElement.getOrigin().getHomeMetadataCollectionName();

            if (deleteOptions.getExternalSourceGUID() == null)
            {
                deleteOptions.setExternalSourceGUID(externalSourceGUID);
                deleteOptions.setExternalSourceName(externalSourceName);
            }
            else if (! deleteOptions.getExternalSourceGUID().equals(externalSourceGUID))
            {
                if (deleteOptions.getDeleteMethod() == DeleteMethod.LOOK_FOR_LINEAGE)
                {
                    deleteOptions.setDeleteMethod(this.hasLineage(assetGUID) ? DeleteMethod.ARCHIVE : DeleteMethod.SOFT_DELETE);
                }

                DeleteOptions otherSourceOptions = new DeleteOptions(deleteOptions);

                otherSourceOptions.setExternalSourceGUID(externalSourceGUID);
                otherSourceOptions.setExternalSourceName(externalSourceName);

                if ((! deleteOptions.getForLineage()) &&
                    ((this.getClassification(externalElement, OpenMetadataType.MEMENTO_CLASSIFICATION.typeName) != null) ||
                     (this.getClassification(externalElement, OpenMetadataType.PROMISE_CLASSIFICATION.typeName) != null)))
                {
                    governanceContext.getOpenMetadataStore().deleteRelationshipInStore(relatedElement.getRelationshipGUID(), otherSourceOptions);
                }
                else
                {
                    governanceContext.getOpenMetadataStore().deleteMetadataElementInStore(externalElement.getElementGUID(), otherSourceOptions);
                }
            }
        }
    }


    /**
     * Return whether an element has any lineage relationships.
     *
     * @param elementGUID unique identifier of the element
     * @return boolean
     * @throws InvalidParameterException invalid parameter
     * @throws UserNotAuthorizedException the service is no longer active
     * @throws PropertyServerException repository error
     */
    private boolean hasLineage(String elementGUID) throws InvalidParameterException,
                                                          UserNotAuthorizedException,
                                                          PropertyServerException
    {
        RelatedMetadataElementList lineage = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(elementGUID,
                                                                                                                 0,
                                                                                                                 OpenMetadataType.LINEAGE_RELATIONSHIP.typeName,
                                                                                                                 0,
                                                                                                                 governanceContext.getMaxPageSize());

        return (lineage != null) && (lineage.getElementList() != null) && (! lineage.getElementList().isEmpty());
    }


    /**
     * Return the elements from external sources that are directly attached to, and anchored to, the asset or one of the
     * assets that its capabilities manage - such as the databases of a database server.  Archived elements are included.
     *
     * @param assetGUID unique identifier of the asset
     * @return list of elements
     * @throws InvalidParameterException invalid parameter
     * @throws UserNotAuthorizedException the service is no longer active
     * @throws PropertyServerException repository error
     */
    private List<RelatedMetadataElement> getExternalElements(String assetGUID) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        List<String> anchorGUIDs = new ArrayList<>();

        anchorGUIDs.add(assetGUID);

        for (RelatedMetadataElement capability : this.getAnchoredElements(assetGUID, assetGUID, OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName))
        {
            for (RelatedMetadataElement managedAsset : this.getAnchoredElements(capability.getElement().getElementGUID(), assetGUID, OpenMetadataType.CAPABILITY_ASSET_USE_RELATIONSHIP.typeName))
            {
                anchorGUIDs.add(managedAsset.getElement().getElementGUID());
            }
        }

        List<RelatedMetadataElement> externalElements = new ArrayList<>();

        for (String anchorGUID : anchorGUIDs)
        {
            for (RelatedMetadataElement element : this.getAnchoredElements(anchorGUID, anchorGUID, null))
            {
                if ((element.getElement().getOrigin() != null) &&
                    (element.getElement().getOrigin().getOriginCategory() == ElementOriginCategory.EXTERNAL_SOURCE))
                {
                    externalElements.add(element);
                }
            }
        }

        return externalElements;
    }


    /**
     * Return the elements, archived or not, that are related to one element and have a particular anchor.
     *
     * @param elementGUID unique identifier of the starting element
     * @param anchorGUID unique identifier of the required anchor
     * @param relationshipTypeName type of relationship to follow - or null for all types
     * @return list of elements
     * @throws InvalidParameterException invalid parameter
     * @throws UserNotAuthorizedException the service is no longer active
     * @throws PropertyServerException repository error
     */
    private List<RelatedMetadataElement> getAnchoredElements(String elementGUID,
                                                             String anchorGUID,
                                                             String relationshipTypeName) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        List<RelatedMetadataElement> anchoredElements = new ArrayList<>();
        QueryOptions                 queryOptions     = new QueryOptions();

        queryOptions.setForLineage(true);
        queryOptions.setStartFrom(0);
        queryOptions.setPageSize(governanceContext.getMaxPageSize());

        RelatedMetadataElementList relatedElements = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(elementGUID,
                                                                                                                         0,
                                                                                                                         relationshipTypeName,
                                                                                                                         queryOptions);

        while ((relatedElements != null) && (relatedElements.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null) &&
                    (anchorGUID.equals(this.getAnchorGUID(relatedElement.getElement()))))
                {
                    anchoredElements.add(relatedElement);
                }
            }

            if (governanceContext.getMaxPageSize() == 0)
            {
                /*
                 * There is no limit on the page size, so everything has been returned.
                 */
                break;
            }

            queryOptions.setStartFrom(queryOptions.getStartFrom() + governanceContext.getMaxPageSize());

            relatedElements = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(elementGUID,
                                                                                                  0,
                                                                                                  relationshipTypeName,
                                                                                                  queryOptions);
        }

        return anchoredElements;
    }


    /**
     * Return the unique identifier of an element's anchor.
     *
     * @param element element to query
     * @return unique identifier, or null if it has no anchor
     */
    private String getAnchorGUID(OpenMetadataElement element)
    {
        final String methodName = "getAnchorGUID";

        AttachedClassification anchors = this.getClassification(element, OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);

        if (anchors != null)
        {
            return propertyHelper.getStringProperty(governanceServiceName,
                                                    OpenMetadataProperty.ANCHOR_GUID.name,
                                                    anchors.getClassificationProperties(),
                                                    methodName);
        }

        return null;
    }


    /**
     * Return one of an element's classifications.
     *
     * @param element element to query
     * @param classificationName name of the classification
     * @return classification, or null if the element does not have it
     */
    private AttachedClassification getClassification(OpenMetadataElement element,
                                                     String              classificationName)
    {
        if (element.getClassifications() != null)
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if ((classification != null) && (classificationName.equals(classification.getClassificationName())))
                {
                    return classification;
                }
            }
        }

        return null;
    }
}
