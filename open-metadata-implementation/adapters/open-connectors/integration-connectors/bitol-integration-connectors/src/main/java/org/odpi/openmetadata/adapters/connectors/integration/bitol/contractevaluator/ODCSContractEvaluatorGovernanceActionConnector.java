/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.adapters.connectors.integration.bitol.ffdc.BitolIntegrationConnectorAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.integration.bitol.common.BitolDocument;
import org.odpi.openmetadata.frameworks.integration.bitol.mapping.BitolMapperBase;
import org.odpi.openmetadata.frameworks.integration.bitol.mapping.DataContractGenerator;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContract;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContractSchemaObject;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ODCSContractEvaluatorGovernanceActionConnector checks an asset against the Bitol Open Data Contract
 * Standard (ODCS) contract that covers it, and reports the result as a guard.
 * <p>
 * The contract is read as it is catalogued: an Agreement classified as a DataSharingAgreement, with its
 * schema, quality rules and service levels.  It is found from the action target called contract, from the
 * contractGUID or contractId request parameters, or from the agreement items that the asset - or the data
 * set or one of the folders that the asset belongs to - is a member of.
 * <p>
 * What is known about the asset is also read from open metadata: the resource properties of its measurement
 * annotations, the fields listed in its declared schema annotations and the literal data values that name it
 * as their source.  Annotations made by a survey of a folder above the asset are used when they describe a
 * file beneath the asset.  The evaluator does not open the asset's data.
 */
public class ODCSContractEvaluatorGovernanceActionConnector extends GeneralGovernanceActionService
{
    private static final int PAGE_SIZE           = 100;
    private static final int MAX_PARENT_DEPTH    = 8;
    private static final int MAX_FINDINGS_LOGGED = 25;
    private static final int MAX_FINDINGS_TEXT   = 2000;

    private static final String SOURCE_FILE_PROPERTY = "sourceFile";

    /**
     * Request parameters passed on to the steps that follow, so they can describe the evaluation.
     */
    static final String CONTRACT_NAME_PARAMETER     = "contractName";
    static final String CONTRACT_RESULT_PARAMETER   = "contractResult";
    static final String CONTRACT_FINDINGS_PARAMETER = "contractFindings";


    /**
     * A contract and how it was found.
     *
     * @param agreement the Agreement element
     * @param agreementItemId the identifier on the link between the contract and the asset, or null
     */
    private record LocatedContract(OpenMetadataElement agreement,
                                   String              agreementItemId)
    {
    }


    /**
     * Default constructor
     */
    public ODCSContractEvaluatorGovernanceActionConnector()
    {
    }


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException a problem within the governance action service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        try
        {
            this.evaluate();
        }
        catch (OMFCheckedExceptionBase error)
        {
            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
    }


    /**
     * Find the asset and its contract, check one against the other and report the result.
     *
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void evaluate() throws InvalidParameterException,
                                   PropertyServerException,
                                   UserNotAuthorizedException
    {
        final String methodName = "evaluate";

        OpenMetadataStore openMetadataStore = governanceContext.getOpenMetadataStore();

        /*
         * Sort out the action targets.  In a governance action process the targets build up from step to
         * step, so the asset has to be picked out from the contract, the steward and any to dos.
         */
        OpenMetadataElement       suppliedContract = null;
        boolean                   stewardSupplied  = false;
        List<OpenMetadataElement> namedAssets      = new ArrayList<>();
        List<OpenMetadataElement> otherElements    = new ArrayList<>();

        if (governanceContext.getActionTargetElements() != null)
        {
            for (ActionTargetElement actionTarget : governanceContext.getActionTargetElements())
            {
                if ((actionTarget == null) || (actionTarget.getTargetElement() == null))
                {
                    continue;
                }

                String              targetName = actionTarget.getActionTargetName();
                OpenMetadataElement element    = actionTarget.getTargetElement();

                if (ODCSContractEvaluatorActionTarget.CONTRACT.getName().equals(targetName))
                {
                    suppliedContract = element;
                }
                else if (ActionTarget.STEWARD.getName().equals(targetName))
                {
                    stewardSupplied = true;
                }
                else if ((ActionTarget.SPONSOR.getName().equals(targetName)) ||
                         (propertyHelper.isTypeOf(element, OpenMetadataType.TO_DO.typeName)) ||
                         (propertyHelper.isTypeOf(element, OpenMetadataType.ACTOR.typeName)))
                {
                    /*
                     * Not something that has a contract.
                     */
                    continue;
                }
                else if ((ODCSContractEvaluatorActionTarget.ASSET.getName().equals(targetName)) ||
                         (ActionTarget.ANY_ELEMENT.getName().equals(targetName)))
                {
                    this.addElement(namedAssets, element);
                }
                else
                {
                    this.addElement(otherElements, element);
                }
            }
        }

        List<OpenMetadataElement> assets = namedAssets.isEmpty() ? otherElements : namedAssets;

        if (assets.isEmpty())
        {
            this.complete(ODCSContractEvaluatorGuard.NO_TARGETS, null, null, null);
            return;
        }

        if (assets.size() > 1)
        {
            this.complete(ODCSContractEvaluatorGuard.MULTIPLE_TARGETS, null, null, null);
            return;
        }

        OpenMetadataElement asset         = assets.get(0);
        String              assetGUID     = asset.getElementGUID();
        String              assetTypeName = asset.getType().getTypeName();

        /*
         * Find the contract.
         */
        List<OpenMetadataElement> parents = this.getParents(openMetadataStore, asset);
        LocatedContract           located = this.locateContract(openMetadataStore, suppliedContract, asset, parents);

        if (located == null)
        {
            AuditLogMessageDefinition messageDefinition =
                    BitolIntegrationConnectorAuditCode.CONTRACT_NOT_FOUND.getMessageDefinition(governanceServiceName,
                                                                                               assetTypeName,
                                                                                               assetGUID,
                                                                                               this.describeMissingContract());

            logRecord(methodName, messageDefinition);
            this.complete(ODCSContractEvaluatorGuard.CONTRACT_NOT_FOUND, null, null, messageDefinition);
            return;
        }

        OpenMetadataElement agreement     = located.agreement();
        String              agreementGUID = agreement.getElementGUID();
        DataContract        contract      = new DataContractGenerator(governanceContext).generateDataContract(agreementGUID);
        String              contractName  = this.getContractName(agreement, contract);

        /*
         * Check the asset against the contract.
         */
        List<ContractMeasurement> measurements     = this.getMeasurements(openMetadataStore, asset, parents);
        String                    schemaObjectName = this.getSchemaObjectName(contract, located.agreementItemId());
        ContractEvaluationResult  result           = new ContractEvaluator(measurements).evaluate(contract, schemaObjectName);

        ODCSContractEvaluatorGuard guard;

        if (result.hasShapeDrift())
        {
            guard = ODCSContractEvaluatorGuard.CONTRACT_CRITICAL_DRIFT;
        }
        else if (result.hasValueViolation())
        {
            guard = ODCSContractEvaluatorGuard.CONTRACT_BUSINESS_VIOLATION;
        }
        else if (result.getCheckCount() == 0)
        {
            guard = ODCSContractEvaluatorGuard.CONTRACT_NOT_MEASURED;
        }
        else
        {
            guard = ODCSContractEvaluatorGuard.CONTRACT_PASSED;
        }

        int findingsLogged = 0;

        for (ContractFinding finding : result.getFindings())
        {
            if ((finding.kind() != ContractFinding.Kind.NOT_MEASURED) && (findingsLogged < MAX_FINDINGS_LOGGED))
            {
                logRecord(methodName,
                          BitolIntegrationConnectorAuditCode.CONTRACT_FINDING.getMessageDefinition(governanceServiceName,
                                                                                                   assetGUID,
                                                                                                   contractName,
                                                                                                   finding.toString()));
                findingsLogged++;
            }
        }

        AuditLogMessageDefinition messageDefinition;

        if (guard == ODCSContractEvaluatorGuard.CONTRACT_NOT_MEASURED)
        {
            messageDefinition = BitolIntegrationConnectorAuditCode.CONTRACT_NOT_MEASURED.getMessageDefinition(governanceServiceName,
                                                                                                              assetTypeName,
                                                                                                              assetGUID,
                                                                                                              contractName,
                                                                                                              Integer.toString(measurements.size()));
        }
        else
        {
            messageDefinition = BitolIntegrationConnectorAuditCode.CONTRACT_EVALUATED.getMessageDefinition(governanceServiceName,
                                                                                                           assetTypeName,
                                                                                                           assetGUID,
                                                                                                           (contract.getVersion() == null) ? "<unknown>" : contract.getVersion(),
                                                                                                           contractName,
                                                                                                           agreementGUID,
                                                                                                           Integer.toString(result.getCheckCount()),
                                                                                                           guard.getName());
        }

        logRecord(methodName, messageDefinition);

        /*
         * Pass the contract, and the steward if one is named, on to the steps that follow.
         */
        List<NewActionTarget> newActionTargets = new ArrayList<>();

        if (suppliedContract == null)
        {
            newActionTargets.add(this.getNewActionTarget(ODCSContractEvaluatorActionTarget.CONTRACT.getName(), agreementGUID));
        }

        String stewardGUID = getProperty(ODCSContractEvaluatorRequestParameter.STEWARD_GUID.getName(), null);

        if ((! stewardSupplied) && (stewardGUID != null) && (! stewardGUID.isBlank()))
        {
            newActionTargets.add(this.getNewActionTarget(ODCSContractEvaluatorActionTarget.STEWARD.getName(), stewardGUID.trim()));
        }

        Map<String, String> newRequestParameters = new HashMap<>();
        String              findings             = result.describeFindings(MAX_FINDINGS_TEXT);

        newRequestParameters.put(CONTRACT_NAME_PARAMETER, contractName);
        newRequestParameters.put(CONTRACT_RESULT_PARAMETER, guard.getName());
        newRequestParameters.put(CONTRACT_FINDINGS_PARAMETER, (findings == null) ? "No problems were found." : findings);

        this.complete(guard, newRequestParameters, newActionTargets, messageDefinition);
    }


    /**
     * Add an element to a list, if it is not already there.
     *
     * @param elements list
     * @param element element
     */
    private void addElement(List<OpenMetadataElement> elements,
                            OpenMetadataElement       element)
    {
        for (OpenMetadataElement existingElement : elements)
        {
            if (existingElement.getElementGUID().equals(element.getElementGUID()))
            {
                return;
            }
        }

        elements.add(element);
    }


    /**
     * Return the data set and folders that the asset belongs to, nearest first.
     *
     * @param openMetadataStore access to open metadata
     * @param asset the asset
     * @return list of elements - empty if the asset is not in a data set or folder
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private List<OpenMetadataElement> getParents(OpenMetadataStore   openMetadataStore,
                                                 OpenMetadataElement asset) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        List<OpenMetadataElement> parents = new ArrayList<>();
        OpenMetadataElement       current = asset;

        while ((current != null) && (parents.size() < MAX_PARENT_DEPTH))
        {
            /*
             * A file is nested in its folder, a folder in its parent folder, and the folder that holds a
             * compound asset is the content of its data set.  In each case this element is at end 2.
             */
            OpenMetadataElement parent = this.getFirstRelatedElement(openMetadataStore, current.getElementGUID(), OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName, true);

            if (parent == null)
            {
                parent = this.getFirstRelatedElement(openMetadataStore, current.getElementGUID(), OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName, true);
            }

            if (parent == null)
            {
                parent = this.getFirstRelatedElement(openMetadataStore, current.getElementGUID(), OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName, true);
            }

            if (parent != null)
            {
                for (OpenMetadataElement knownParent : parents)
                {
                    if (knownParent.getElementGUID().equals(parent.getElementGUID()))
                    {
                        return parents;
                    }
                }

                if (parent.getElementGUID().equals(asset.getElementGUID()))
                {
                    return parents;
                }

                parents.add(parent);
            }

            current = parent;
        }

        return parents;
    }


    /**
     * Return the first element linked to an element by a type of relationship, on a particular side.
     *
     * @param openMetadataStore access to open metadata
     * @param elementGUID unique identifier of the starting element
     * @param relationshipTypeName type of relationship
     * @param relatedElementAtEnd1 is the element wanted at end 1 of the relationship?
     * @return related element or null
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private OpenMetadataElement getFirstRelatedElement(OpenMetadataStore openMetadataStore,
                                                       String            elementGUID,
                                                       String            relationshipTypeName,
                                                       boolean           relatedElementAtEnd1) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        List<RelatedMetadataElement> relatedElements = this.getRelatedElements(openMetadataStore, elementGUID, relationshipTypeName, relatedElementAtEnd1);

        return relatedElements.isEmpty() ? null : relatedElements.get(0).getElement();
    }


    /**
     * Return the elements linked to an element by a type of relationship, on a particular side.
     *
     * @param openMetadataStore access to open metadata
     * @param elementGUID unique identifier of the starting element
     * @param relationshipTypeName type of relationship
     * @param relatedElementAtEnd1 are the elements wanted at end 1 of the relationship?
     * @return related elements - empty if there are none
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private List<RelatedMetadataElement> getRelatedElements(OpenMetadataStore openMetadataStore,
                                                            String            elementGUID,
                                                            String            relationshipTypeName,
                                                            boolean           relatedElementAtEnd1) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        List<RelatedMetadataElement> relatedElements = new ArrayList<>();
        int                          startFrom       = 0;

        RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                                       relatedElementAtEnd1 ? 2 : 1,
                                                                                       relationshipTypeName,
                                                                                       startFrom,
                                                                                       PAGE_SIZE);

        while ((page != null) && (page.getElementList() != null) && (! page.getElementList().isEmpty()))
        {
            for (RelatedMetadataElement relatedElement : page.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null) &&
                    (relatedElement.getElementAtEnd1() == relatedElementAtEnd1))
                {
                    relatedElements.add(relatedElement);
                }
            }

            startFrom = startFrom + PAGE_SIZE;
            page      = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                     relatedElementAtEnd1 ? 2 : 1,
                                                                     relationshipTypeName,
                                                                     startFrom,
                                                                     PAGE_SIZE);
        }

        return relatedElements;
    }


    /**
     * Find the contract for the asset.
     *
     * @param openMetadataStore access to open metadata
     * @param suppliedContract contract passed as an action target, or null
     * @param asset the asset
     * @param parents the data set and folders that the asset belongs to
     * @return the contract, or null if there is none
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private LocatedContract locateContract(OpenMetadataStore         openMetadataStore,
                                           OpenMetadataElement       suppliedContract,
                                           OpenMetadataElement       asset,
                                           List<OpenMetadataElement> parents) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName = "locateContract";

        List<OpenMetadataElement> members = new ArrayList<>();

        members.add(asset);
        members.addAll(parents);

        /*
         * The agreements that the asset belongs to are needed whichever way the contract is named, because
         * the link to the asset may say which part of the contract describes it.
         */
        List<RelatedMetadataElement> agreementItems = new ArrayList<>();

        for (OpenMetadataElement member : members)
        {
            for (RelatedMetadataElement agreementItem : this.getRelatedElements(openMetadataStore,
                                                                                member.getElementGUID(),
                                                                                OpenMetadataType.AGREEMENT_ITEM_RELATIONSHIP.typeName,
                                                                                true))
            {
                if (propertyHelper.isClassified(agreementItem.getElement(), OpenMetadataType.DATA_SHARING_AGREEMENT_CLASSIFICATION.typeName))
                {
                    agreementItems.add(agreementItem);
                }
            }
        }

        OpenMetadataElement namedContract = suppliedContract;

        if (namedContract == null)
        {
            String contractGUID = getProperty(ODCSContractEvaluatorRequestParameter.CONTRACT_GUID.getName(), null);

            if ((contractGUID != null) && (! contractGUID.isBlank()))
            {
                namedContract = openMetadataStore.getMetadataElementByGUID(contractGUID.trim());
            }
        }

        if (namedContract == null)
        {
            String contractId = getProperty(ODCSContractEvaluatorRequestParameter.CONTRACT_ID.getName(), null);

            if ((contractId != null) && (! contractId.isBlank()))
            {
                namedContract = this.getContractById(openMetadataStore,
                                                     contractId.trim(),
                                                     getProperty(ODCSContractEvaluatorRequestParameter.CONTRACT_VERSION.getName(), null));

                if (namedContract == null)
                {
                    return null;
                }
            }
        }

        if (namedContract != null)
        {
            if (! propertyHelper.isTypeOf(namedContract, OpenMetadataType.AGREEMENT.typeName))
            {
                return null;
            }

            for (RelatedMetadataElement agreementItem : agreementItems)
            {
                if (agreementItem.getElement().getElementGUID().equals(namedContract.getElementGUID()))
                {
                    return new LocatedContract(namedContract, this.getAgreementItemId(agreementItem, methodName));
                }
            }

            return new LocatedContract(namedContract, null);
        }

        if (agreementItems.isEmpty())
        {
            return null;
        }

        /*
         * The nearest agreement wins: one that names the asset itself, before one that names its data set or
         * a folder above it.  Where there are several at the same distance, the highest version is used.
         */
        String                 nearestMemberGUID = null;
        RelatedMetadataElement chosen            = null;

        for (OpenMetadataElement member : members)
        {
            for (RelatedMetadataElement agreementItem : this.getRelatedElements(openMetadataStore,
                                                                                member.getElementGUID(),
                                                                                OpenMetadataType.AGREEMENT_ITEM_RELATIONSHIP.typeName,
                                                                                true))
            {
                if (propertyHelper.isClassified(agreementItem.getElement(), OpenMetadataType.DATA_SHARING_AGREEMENT_CLASSIFICATION.typeName))
                {
                    if ((chosen == null) ||
                        (compareVersions(this.getVersion(agreementItem.getElement()), this.getVersion(chosen.getElement())) > 0))
                    {
                        chosen            = agreementItem;
                        nearestMemberGUID = member.getElementGUID();
                    }
                }
            }

            if (nearestMemberGUID != null)
            {
                break;
            }
        }

        return (chosen == null) ? null : new LocatedContract(chosen.getElement(), this.getAgreementItemId(chosen, methodName));
    }


    /**
     * Return the identifier on the link between a contract and one of its items.
     *
     * @param agreementItem link to the agreement
     * @param methodName calling method
     * @return identifier or null
     */
    private String getAgreementItemId(RelatedMetadataElement agreementItem,
                                      String                 methodName)
    {
        return propertyHelper.getStringProperty(governanceServiceName,
                                                OpenMetadataProperty.AGREEMENT_ITEM_ID.name,
                                                agreementItem.getRelationshipProperties(),
                                                methodName);
    }


    /**
     * Find the Agreement for a contract from the id in its ODCS document.  Each version of a contract is a
     * separate Agreement whose qualified name holds the id and the version.
     *
     * @param openMetadataStore access to open metadata
     * @param contractId id from the ODCS document
     * @param contractVersion version wanted, or null for the highest version
     * @return the Agreement, or null if there is none
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private OpenMetadataElement getContractById(OpenMetadataStore openMetadataStore,
                                                String            contractId,
                                                String            contractVersion) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        final String methodName = "getContractById";

        String unversionedName = BitolMapperBase.getDocumentQualifiedName(BitolDocument.DATA_CONTRACT_KIND, contractId, null);

        if ((contractVersion != null) && (! contractVersion.isBlank()))
        {
            return openMetadataStore.getMetadataElementByUniqueName(BitolMapperBase.getDocumentQualifiedName(BitolDocument.DATA_CONTRACT_KIND, contractId, contractVersion.trim()),
                                                                    OpenMetadataProperty.QUALIFIED_NAME.name);
        }

        OpenMetadataElement highestVersion = null;
        int                 startFrom      = 0;

        List<OpenMetadataElement> page = openMetadataStore.findMetadataElementsWithString(unversionedName,
                                                                                          OpenMetadataType.AGREEMENT.typeName,
                                                                                          startFrom,
                                                                                          PAGE_SIZE);

        while ((page != null) && (! page.isEmpty()))
        {
            for (OpenMetadataElement agreement : page)
            {
                if (agreement != null)
                {
                    String qualifiedName = propertyHelper.getStringProperty(governanceServiceName,
                                                                            OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                            agreement.getElementProperties(),
                                                                            methodName);

                    if ((qualifiedName != null) &&
                        ((qualifiedName.equals(unversionedName)) || (qualifiedName.startsWith(unversionedName + "::"))) &&
                        (! propertyHelper.isClassified(agreement, OpenMetadataType.MEMENTO_CLASSIFICATION.typeName)) &&
                        ((highestVersion == null) || (compareVersions(this.getVersion(agreement), this.getVersion(highestVersion)) > 0)))
                    {
                        highestVersion = agreement;
                    }
                }
            }

            startFrom = startFrom + PAGE_SIZE;
            page      = openMetadataStore.findMetadataElementsWithString(unversionedName,
                                                                         OpenMetadataType.AGREEMENT.typeName,
                                                                         startFrom,
                                                                         PAGE_SIZE);
        }

        return highestVersion;
    }


    /**
     * Return the version of a contract.
     *
     * @param agreement the Agreement
     * @return version identifier or null
     */
    private String getVersion(OpenMetadataElement agreement)
    {
        final String methodName = "getVersion";

        return propertyHelper.getStringProperty(governanceServiceName,
                                                OpenMetadataProperty.VERSION_IDENTIFIER.name,
                                                agreement.getElementProperties(),
                                                methodName);
    }


    /**
     * Compare two version identifiers.  The numbers in them are compared as numbers, so 1.10.0 is higher
     * than 1.9.0.
     *
     * @param version1 first version (may be null)
     * @param version2 second version (may be null)
     * @return positive if the first is higher, negative if the second is higher, zero if they are the same
     */
    static int compareVersions(String version1,
                               String version2)
    {
        if (version1 == null)
        {
            return (version2 == null) ? 0 : -1;
        }

        if (version2 == null)
        {
            return 1;
        }

        String[] parts1 = version1.split("[^0-9A-Za-z]+");
        String[] parts2 = version2.split("[^0-9A-Za-z]+");

        for (int i = 0; i < Math.max(parts1.length, parts2.length); i++)
        {
            String part1 = (i < parts1.length) ? parts1[i] : "0";
            String part2 = (i < parts2.length) ? parts2[i] : "0";

            int comparison;

            if ((part1.matches("[0-9]{1,18}")) && (part2.matches("[0-9]{1,18}")))
            {
                comparison = Long.compare(Long.parseLong(part1), Long.parseLong(part2));
            }
            else
            {
                comparison = part1.compareTo(part2);
            }

            if (comparison != 0)
            {
                return comparison;
            }
        }

        return 0;
    }


    /**
     * Describe why no contract was found.
     *
     * @return text
     */
    private String describeMissingContract()
    {
        String contractGUID = getProperty(ODCSContractEvaluatorRequestParameter.CONTRACT_GUID.getName(), null);
        String contractId   = getProperty(ODCSContractEvaluatorRequestParameter.CONTRACT_ID.getName(), null);

        if ((contractGUID != null) && (! contractGUID.isBlank()))
        {
            return "the element named in the contractGUID request parameter, " + contractGUID + ", is not an Agreement";
        }

        if ((contractId != null) && (! contractId.isBlank()))
        {
            return "there is no Agreement for the contract named in the contractId request parameter, " + contractId;
        }

        return "neither it, nor the data set or folders that it belongs to, is an agreement item of a data sharing agreement";
    }


    /**
     * Return the name to use for a contract in messages.
     *
     * @param agreement the Agreement
     * @param contract the contract
     * @return name
     */
    private String getContractName(OpenMetadataElement agreement,
                                   DataContract        contract)
    {
        final String methodName = "getContractName";

        String displayName = propertyHelper.getStringProperty(governanceServiceName,
                                                              OpenMetadataProperty.DISPLAY_NAME.name,
                                                              agreement.getElementProperties(),
                                                              methodName);

        if ((displayName != null) && (! displayName.isBlank()))
        {
            return displayName;
        }

        if ((contract.getName() != null) && (! contract.getName().isBlank()))
        {
            return contract.getName();
        }

        return (contract.getId() == null) ? agreement.getElementGUID() : contract.getId();
    }


    /**
     * Decide which schema object in the contract describes the asset.
     *
     * @param contract the contract
     * @param agreementItemId identifier on the link between the contract and the asset, or null
     * @return name of the schema object, or null to check the asset against all of them
     */
    private String getSchemaObjectName(DataContract contract,
                                       String       agreementItemId)
    {
        String schemaObjectName = getProperty(ODCSContractEvaluatorRequestParameter.SCHEMA_OBJECT_NAME.getName(), null);

        if ((schemaObjectName != null) && (! schemaObjectName.isBlank()))
        {
            return schemaObjectName.trim();
        }

        if ((agreementItemId != null) && (contract.getSchema() != null))
        {
            for (DataContractSchemaObject schemaObject : contract.getSchema())
            {
                if ((schemaObject != null) && (agreementItemId.equalsIgnoreCase(schemaObject.getName())))
                {
                    return schemaObject.getName();
                }
            }
        }

        return null;
    }


    /**
     * Read what is known about the asset: the fields that its files declare, then the measurements from its
     * annotations (oldest first, so the newest value of a measurement is the one used), then its data values.
     *
     * @param openMetadataStore access to open metadata
     * @param asset the asset
     * @param parents the data set and folders that the asset belongs to
     * @return measurements
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private List<ContractMeasurement> getMeasurements(OpenMetadataStore         openMetadataStore,
                                                      OpenMetadataElement       asset,
                                                      List<OpenMetadataElement> parents) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        final String methodName = "getMeasurements";

        /*
         * The annotations from a survey of the asset itself all describe the asset.  A survey of a folder
         * above it describes many things, so only its annotations for files beneath the asset are used.
         */
        List<OpenMetadataElement> annotations = new ArrayList<>();

        for (RelatedMetadataElement relatedAnnotation : this.getRelatedElements(openMetadataStore,
                                                                                asset.getElementGUID(),
                                                                                OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                false))
        {
            annotations.add(relatedAnnotation.getElement());
        }

        String assetPath = this.getPath(asset);

        if (assetPath != null)
        {
            for (OpenMetadataElement parent : parents)
            {
                for (RelatedMetadataElement relatedAnnotation : this.getRelatedElements(openMetadataStore,
                                                                                        parent.getElementGUID(),
                                                                                        OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                        false))
                {
                    Map<String, String> resourceProperties = propertyHelper.getStringMapFromProperty(governanceServiceName,
                                                                                                     OpenMetadataProperty.RESOURCE_PROPERTIES.name,
                                                                                                     relatedAnnotation.getElement().getElementProperties(),
                                                                                                     methodName);

                    if ((resourceProperties != null) && (isBeneath(resourceProperties.get(SOURCE_FILE_PROPERTY), assetPath)))
                    {
                        annotations.add(relatedAnnotation.getElement());
                    }
                }
            }
        }

        annotations.sort(Comparator.comparing(this::getLastChangeTime, Comparator.nullsFirst(Comparator.naturalOrder())));

        List<ContractMeasurement> declaredFields = new ArrayList<>();
        List<ContractMeasurement> measurements   = new ArrayList<>();

        for (OpenMetadataElement annotation : annotations)
        {
            String source = annotation.getType().getTypeName() + " " + annotation.getElementGUID();

            if (propertyHelper.isTypeOf(annotation, OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName))
            {
                measurements.addAll(ContractMeasurements.fromResourceProperties(propertyHelper.getStringMapFromProperty(governanceServiceName,
                                                                                                                         OpenMetadataProperty.RESOURCE_PROPERTIES.name,
                                                                                                                         annotation.getElementProperties(),
                                                                                                                         methodName),
                                                                                source));
            }
            else if (propertyHelper.isTypeOf(annotation, OpenMetadataType.SCHEMA_ANALYSIS_ANNOTATION.typeName))
            {
                declaredFields.addAll(ContractMeasurements.fromDeclaredSchema(propertyHelper.getStringProperty(governanceServiceName,
                                                                                                               OpenMetadataProperty.JSON_PROPERTIES.name,
                                                                                                               annotation.getElementProperties(),
                                                                                                               methodName),
                                                                              source));
            }
        }

        /*
         * A literal data value that names the asset as its source is a measurement of the asset.
         */
        for (RelatedMetadataElement relatedDataValue : this.getRelatedElements(openMetadataStore,
                                                                               asset.getElementGUID(),
                                                                               OpenMetadataType.DATA_VALUE_SOURCE_RELATIONSHIP.typeName,
                                                                               true))
        {
            OpenMetadataElement dataValue = relatedDataValue.getElement();

            String name  = propertyHelper.getStringProperty(governanceServiceName, OpenMetadataProperty.DISPLAY_NAME.name, dataValue.getElementProperties(), methodName);
            String value = propertyHelper.getStringProperty(governanceServiceName, OpenMetadataProperty.DATA_VALUE.name, dataValue.getElementProperties(), methodName);

            if ((name != null) && (value != null))
            {
                Map<String, String> additionalProperties = propertyHelper.getStringMapFromProperty(governanceServiceName,
                                                                                                   OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                                                   dataValue.getElementProperties(),
                                                                                                   methodName);
                String unit = null;

                if (additionalProperties != null)
                {
                    unit = (additionalProperties.get("unit") != null) ? additionalProperties.get("unit") : additionalProperties.get("units");
                }

                measurements.add(new ContractMeasurement(name,
                                                         value,
                                                         unit,
                                                         propertyHelper.getStringProperty(governanceServiceName, OpenMetadataProperty.DATA_TYPE.name, dataValue.getElementProperties(), methodName),
                                                         dataValue.getType().getTypeName() + " " + dataValue.getElementGUID()));
            }
        }

        declaredFields.addAll(measurements);

        return declaredFields;
    }


    /**
     * Return the location of an asset in its file system.
     *
     * @param asset the asset
     * @return path name, or null if the asset does not have one
     */
    private String getPath(OpenMetadataElement asset)
    {
        final String methodName = "getPath";

        String pathName = propertyHelper.getStringProperty(governanceServiceName,
                                                           OpenMetadataProperty.PATH_NAME.name,
                                                           asset.getElementProperties(),
                                                           methodName);

        if ((pathName == null) || (pathName.isBlank()))
        {
            pathName = propertyHelper.getStringProperty(governanceServiceName,
                                                        OpenMetadataProperty.RESOURCE_NAME.name,
                                                        asset.getElementProperties(),
                                                        methodName);
        }

        return ((pathName == null) || (pathName.isBlank())) ? null : pathName;
    }


    /**
     * Is a file the asset itself, or beneath it?
     *
     * @param sourceFile path name of a file that an annotation describes (may be null)
     * @param assetPath path name of the asset
     * @return boolean
     */
    static boolean isBeneath(String sourceFile,
                             String assetPath)
    {
        if ((sourceFile == null) || (assetPath == null))
        {
            return false;
        }

        String directory = assetPath.endsWith("/") ? assetPath : assetPath + "/";

        return (sourceFile.equals(assetPath)) || (sourceFile.startsWith(directory));
    }


    /**
     * Return the time that an element was last changed.
     *
     * @param element element
     * @return update time, or the creation time if it has not been updated; null if neither is known
     */
    private Date getLastChangeTime(OpenMetadataElement element)
    {
        if (element.getVersions() == null)
        {
            return null;
        }

        if (element.getVersions().getUpdateTime() != null)
        {
            return element.getVersions().getUpdateTime();
        }

        return element.getVersions().getCreateTime();
    }


    /**
     * Build an action target for the next governance action.
     *
     * @param actionTargetName name of the action target
     * @param elementGUID unique identifier of the element
     * @return new action target
     */
    private NewActionTarget getNewActionTarget(String actionTargetName,
                                               String elementGUID)
    {
        NewActionTarget newActionTarget = new NewActionTarget();

        newActionTarget.setActionTargetName(actionTargetName);
        newActionTarget.setActionTargetGUID(elementGUID);

        return newActionTarget;
    }


    /**
     * Record the result.
     *
     * @param guard guard that describes the result
     * @param newRequestParameters request parameters for the steps that follow (may be null)
     * @param newActionTargets action targets for the steps that follow (may be null)
     * @param messageDefinition message that describes the result, or null to use the guard's description
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void complete(ODCSContractEvaluatorGuard guard,
                          Map<String, String>        newRequestParameters,
                          List<NewActionTarget>      newActionTargets,
                          AuditLogMessageDefinition  messageDefinition) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        List<String> outputGuards = new ArrayList<>();

        outputGuards.add(guard.getName());

        List<NewActionTarget> actionTargets = ((newActionTargets == null) || (newActionTargets.isEmpty())) ? null : newActionTargets;

        if (messageDefinition == null)
        {
            governanceContext.recordCompletionStatus(guard.getCompletionStatus(), outputGuards, newRequestParameters, actionTargets, guard.getDescription());
        }
        else
        {
            governanceContext.recordCompletionStatus(guard.getCompletionStatus(), outputGuards, newRequestParameters, actionTargets, messageDefinition);
        }
    }
}
