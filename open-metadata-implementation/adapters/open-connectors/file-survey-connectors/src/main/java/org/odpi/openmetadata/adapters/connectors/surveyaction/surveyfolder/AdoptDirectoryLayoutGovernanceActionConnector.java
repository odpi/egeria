/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutActionTarget;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutGuard;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.FolderLayoutClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.GovernanceDefinitionClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutReader;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LayoutStandardRuleProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * AdoptDirectoryLayoutGovernanceActionConnector turns a proposed layout into the layout standard for a
 * directory.  The folder survey proposes a layout for a directory that has none (layoutAnalysis request
 * parameter set to VALIDATE_OR_PROPOSE).  Once a steward has reviewed the proposal, this service stores it as
 * a DataFolderLayoutSpecification so that later surveys check the directory against it.
 * <ul>
 *     <li>The action target is either the directory (FileFolder) or the DirectoryStructureAnnotation that
 *     holds the proposal.  When it is the directory, the most recent proposal for it is used.</li>
 *     <li>The layoutTemplate request parameter replaces the proposal - use it to adopt a layout that the
 *     steward has corrected.</li>
 *     <li>The layout is stored as a DataFolderLayoutSpecification.  A LayoutStandardRule is created, linked to
 *     the specification with DataFolderLayoutDefinition and to the directory with GovernedBy.  Its enforcement
 *     mode is the enforcementMode request parameter, or advisory if that is not set.</li>
 *     <li>The version identifier of the specification is the versionIdentifier request parameter, or 1.0 if
 *     that is not set.  It is part of the unique name of the specification and of its path segments.</li>
 *     <li>A proposal whose homogeneity is lower than the minimumHomogeneity request parameter is not adopted.</li>
 *     <li>A directory that already has a layout standard is not changed.</li>
 * </ul>
 * The output guard is layout-adopted if a layout was adopted for at least one action target.
 */
public class AdoptDirectoryLayoutGovernanceActionConnector extends GeneralGovernanceActionService
{
    static final String ENFORCED = "enforced";
    static final String ADVISORY = "advisory";

    static final String DEFAULT_VERSION_IDENTIFIER = "1.0";

    private static final int PAGE_SIZE = 100;


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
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
            List<ActionTargetElement> actionTargets = governanceContext.getActionTargetElements();

            if ((actionTargets == null) || (actionTargets.isEmpty()))
            {
                this.complete(AdoptDirectoryLayoutGuard.NO_TARGETS, null);
                return;
            }

            /*
             * Check the request parameters before anything is changed.
             */
            String suppliedTemplate    = this.getNonBlankProperty(AdoptDirectoryLayoutRequestParameter.LAYOUT_TEMPLATE.getName());
            String enforcementMode     = this.getNonBlankProperty(AdoptDirectoryLayoutRequestParameter.ENFORCEMENT_MODE.getName());
            String versionIdentifier   = this.getNonBlankProperty(AdoptDirectoryLayoutRequestParameter.VERSION_IDENTIFIER.getName());
            String minimumHomogeneity  = this.getNonBlankProperty(AdoptDirectoryLayoutRequestParameter.MINIMUM_HOMOGENEITY.getName());
            int    homogeneityRequired = 0;

            DirectoryLayout suppliedLayout = null;
            String          invalidReason  = null;

            if (enforcementMode != null)
            {
                enforcementMode = enforcementMode.toLowerCase();

                if ((! ENFORCED.equals(enforcementMode)) && (! ADVISORY.equals(enforcementMode)))
                {
                    invalidReason = "the enforcementMode request parameter is " + enforcementMode + " rather than enforced or advisory";
                }
            }

            if (minimumHomogeneity != null)
            {
                try
                {
                    homogeneityRequired = Integer.parseInt(minimumHomogeneity);
                }
                catch (NumberFormatException notNumber)
                {
                    invalidReason = "the minimumHomogeneity request parameter is " + minimumHomogeneity + " rather than a number";
                }
            }

            if (suppliedTemplate != null)
            {
                try
                {
                    suppliedLayout = DirectoryLayout.fromTemplate(suppliedTemplate);

                    if (suppliedLayout.isEmpty())
                    {
                        invalidReason = "the layoutTemplate request parameter does not describe any files or directories";
                    }
                }
                catch (IllegalArgumentException invalidTemplate)
                {
                    invalidReason = "the layoutTemplate request parameter is not valid: " + invalidTemplate.getMessage();
                }
            }

            if (invalidReason != null)
            {
                logRecord(methodName, SurveyServiceAuditCode.LAYOUT_NOT_ADOPTED.getMessageDefinition(governanceServiceName,
                                                                                                     "<all>",
                                                                                                     AdoptDirectoryLayoutGuard.INVALID_REQUEST_PARAMETER.getName(),
                                                                                                     invalidReason));

                this.complete(AdoptDirectoryLayoutGuard.INVALID_REQUEST_PARAMETER, null);
                return;
            }

            /*
             * Adopt a layout for each action target.
             */
            OpenMetadataStore         openMetadataStore = governanceContext.getOpenMetadataStore();
            List<NewActionTarget>     newActionTargets  = new ArrayList<>();
            AdoptDirectoryLayoutGuard firstProblem      = null;
            int                       adoptedCount      = 0;

            for (ActionTargetElement actionTarget : actionTargets)
            {
                if ((actionTarget == null) || (actionTarget.getTargetElement() == null))
                {
                    continue;
                }

                AdoptDirectoryLayoutGuard guard = this.adoptLayout(openMetadataStore,
                                                                   actionTarget.getTargetElement(),
                                                                   suppliedLayout,
                                                                   enforcementMode,
                                                                   (versionIdentifier == null) ? DEFAULT_VERSION_IDENTIFIER : versionIdentifier,
                                                                   homogeneityRequired,
                                                                   newActionTargets);

                if (guard == AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED)
                {
                    adoptedCount++;
                }
                else if (firstProblem == null)
                {
                    firstProblem = guard;
                }
            }

            if (adoptedCount > 0)
            {
                this.complete(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED, newActionTargets);
            }
            else if (firstProblem != null)
            {
                this.complete(firstProblem, null);
            }
            else
            {
                this.complete(AdoptDirectoryLayoutGuard.NO_TARGETS, null);
            }
        }
        catch (OMFCheckedExceptionBase error)
        {
            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
    }


    /**
     * Adopt a layout for one action target.
     *
     * @param openMetadataStore access to open metadata
     * @param targetElement the directory, or the annotation that holds the proposal
     * @param suppliedLayout layout from the request parameters (null to use the proposal)
     * @param enforcementMode enforcement mode for a new rule (null for no rule)
     * @param versionIdentifier version of the layout
     * @param homogeneityRequired lowest homogeneity of a proposal that may be adopted
     * @param newActionTargets list to add the new elements to
     * @return guard that describes what happened
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private AdoptDirectoryLayoutGuard adoptLayout(OpenMetadataStore     openMetadataStore,
                                                  OpenMetadataElement   targetElement,
                                                  DirectoryLayout       suppliedLayout,
                                                  String                enforcementMode,
                                                  String                versionIdentifier,
                                                  int                   homogeneityRequired,
                                                  List<NewActionTarget> newActionTargets) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        final String methodName = "adoptLayout";

        /*
         * Work out which directory is to have the layout, and which proposal it comes from.
         */
        OpenMetadataElement folder;
        OpenMetadataElement proposal = null;

        if (propertyHelper.isTypeOf(targetElement, OpenMetadataType.FILE_FOLDER.typeName))
        {
            folder = targetElement;

            if (suppliedLayout == null)
            {
                proposal = this.getLatestProposal(openMetadataStore, folder.getElementGUID());
            }
        }
        else if (propertyHelper.isTypeOf(targetElement, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName))
        {
            proposal = targetElement;
            folder   = this.getDescribedFolder(openMetadataStore, proposal.getElementGUID());

            if (folder == null)
            {
                return this.notAdopted(targetElement.getElementGUID(),
                                       AdoptDirectoryLayoutGuard.INVALID_ACTION_TARGET_TYPE,
                                       "the annotation does not describe a directory");
            }
        }
        else
        {
            return this.notAdopted(targetElement.getElementGUID(),
                                   AdoptDirectoryLayoutGuard.INVALID_ACTION_TARGET_TYPE,
                                   "its type is " + targetElement.getType().getTypeName() + " rather than " + OpenMetadataType.FILE_FOLDER.typeName + " or " + OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName);
        }

        String folderGUID = folder.getElementGUID();

        if (! new FolderLayoutReader(openMetadataStore, governanceServiceName).getGovernedLayouts(folderGUID).isEmpty())
        {
            return this.notAdopted(folderGUID,
                                   AdoptDirectoryLayoutGuard.LAYOUT_ALREADY_DEFINED,
                                   "the directory already has a layout standard");
        }

        /*
         * Work out which layout to adopt.
         */
        DirectoryLayout layout = suppliedLayout;
        String          source = "Layout supplied by a steward.";

        if (layout == null)
        {
            String proposedTemplate = null;

            if (proposal != null)
            {
                proposedTemplate = propertyHelper.getStringProperty(governanceServiceName,
                                                                    OpenMetadataProperty.PROPOSED_TEMPLATE.name,
                                                                    proposal.getElementProperties(),
                                                                    methodName);
            }

            if ((proposedTemplate == null) || (proposedTemplate.isBlank()))
            {
                return this.notAdopted(folderGUID,
                                       AdoptDirectoryLayoutGuard.NO_PROPOSED_LAYOUT,
                                       "no layout has been proposed for the directory");
            }

            int homogeneity = propertyHelper.getIntProperty(governanceServiceName,
                                                            OpenMetadataProperty.HOMOGENEITY.name,
                                                            proposal.getElementProperties(),
                                                            methodName);

            if (homogeneity < homogeneityRequired)
            {
                return this.notAdopted(folderGUID,
                                       AdoptDirectoryLayoutGuard.HOMOGENEITY_TOO_LOW,
                                       "the homogeneity of the proposed layout is " + homogeneity + " and the minimum is " + homogeneityRequired);
            }

            try
            {
                layout = DirectoryLayout.fromTemplate(proposedTemplate);
            }
            catch (IllegalArgumentException invalidTemplate)
            {
                return this.notAdopted(folderGUID,
                                       AdoptDirectoryLayoutGuard.NO_PROPOSED_LAYOUT,
                                       "the proposed layout is not valid: " + invalidTemplate.getMessage());
            }

            if (layout.isEmpty())
            {
                return this.notAdopted(folderGUID,
                                       AdoptDirectoryLayoutGuard.NO_PROPOSED_LAYOUT,
                                       "the proposed layout does not describe any files or directories");
            }

            source = "Layout proposed by the folder survey; " + homogeneity + "% of the sibling directories shared it when it was adopted.";
        }

        /*
         * Store the layout.
         */
        String folderQualifiedName = propertyHelper.getStringProperty(governanceServiceName,
                                                                      OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                      folder.getElementProperties(),
                                                                      methodName);
        String folderName          = propertyHelper.getStringProperty(governanceServiceName,
                                                                      OpenMetadataProperty.DISPLAY_NAME.name,
                                                                      folder.getElementProperties(),
                                                                      methodName);

        if (folderName == null)
        {
            folderName = folderQualifiedName;
        }

        String specificationName          = OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName + "::" + folderQualifiedName;
        String specificationQualifiedName = DirectoryLayoutCataloguer.getVersionedQualifiedName(specificationName, versionIdentifier);
        String ruleQualifiedName          = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + folderQualifiedName;
        String ruleEnforcementMode        = (enforcementMode == null) ? ADVISORY : enforcementMode;

        DirectoryLayoutCataloguer cataloguer = new DirectoryLayoutCataloguer(governanceContext);

        String specificationGUID = cataloguer.catalogLayout(specificationName,
                                                            versionIdentifier,
                                                            "Layout of " + folderName,
                                                            source,
                                                            layout);

        newActionTargets.add(this.getNewActionTarget(AdoptDirectoryLayoutActionTarget.DIRECTORY_LAYOUT.getName(), specificationGUID));

        /*
         * The directory is governed by a rule that requires the layout.  Other directories can be governed by
         * the same rule.
         */
        GovernanceDefinitionClient ruleClient = governanceContext.getGovernanceDefinitionClient(OpenMetadataType.LAYOUT_STANDARD_RULE.typeName);

        NewElementOptions newElementOptions = new NewElementOptions(ruleClient.getMetadataSourceOptions());

        newElementOptions.setIsOwnAnchor(true);

        LayoutStandardRuleProperties ruleProperties = new LayoutStandardRuleProperties();

        ruleProperties.setQualifiedName(ruleQualifiedName);
        ruleProperties.setDisplayName("Layout standard for " + folderName);
        ruleProperties.setDescription("The files and directories beneath a directory governed by this rule follow the layout of " + folderName + ".");
        ruleProperties.setEnforcementMode(ruleEnforcementMode);

        String ruleGUID = ruleClient.createGovernanceDefinition(newElementOptions, null, ruleProperties, null);

        FolderLayoutClient folderLayoutClient = governanceContext.getFolderLayoutClient();

        folderLayoutClient.linkDataFolderLayoutDefinition(ruleGUID, specificationGUID, folderLayoutClient.getMakeAnchorOptions(false), null);

        ruleClient.addGovernanceDefinitionToElement(folderGUID, ruleGUID, ruleClient.getMakeAnchorOptions(false), null);

        newActionTargets.add(this.getNewActionTarget(AdoptDirectoryLayoutActionTarget.LAYOUT_STANDARD_RULE.getName(), ruleGUID));

        logRecord(methodName, SurveyServiceAuditCode.LAYOUT_ADOPTED.getMessageDefinition(governanceServiceName,
                                                                                         specificationQualifiedName,
                                                                                         folderQualifiedName,
                                                                                         ruleQualifiedName,
                                                                                         ruleEnforcementMode));

        return AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED;
    }


    /**
     * Return the most recent layout proposed for a directory.
     *
     * @param openMetadataStore access to open metadata
     * @param folderGUID unique identifier of the directory
     * @return annotation that holds the proposal, or null
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private OpenMetadataElement getLatestProposal(OpenMetadataStore openMetadataStore,
                                                  String            folderGUID) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        final String methodName = "getLatestProposal";

        OpenMetadataElement latestProposal = null;
        Date                latestTime     = null;
        int                 startFrom      = 0;

        RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(folderGUID,
                                                                                       1,
                                                                                       OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                       startFrom,
                                                                                       PAGE_SIZE);

        while ((page != null) && (page.getElementList() != null) && (! page.getElementList().isEmpty()))
        {
            for (RelatedMetadataElement relatedElement : page.getElementList())
            {
                if ((relatedElement != null) &&
                    (relatedElement.getElement() != null) &&
                    (propertyHelper.isTypeOf(relatedElement.getElement(), OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName)))
                {
                    OpenMetadataElement annotation = relatedElement.getElement();

                    String proposedTemplate = propertyHelper.getStringProperty(governanceServiceName,
                                                                               OpenMetadataProperty.PROPOSED_TEMPLATE.name,
                                                                               annotation.getElementProperties(),
                                                                               methodName);

                    if ((proposedTemplate != null) && (! proposedTemplate.isBlank()))
                    {
                        Date annotationTime = this.getLastChangeTime(annotation);

                        if ((latestProposal == null) ||
                            ((annotationTime != null) && ((latestTime == null) || (annotationTime.after(latestTime)))))
                        {
                            latestProposal = annotation;
                            latestTime     = annotationTime;
                        }
                    }
                }
            }

            startFrom = startFrom + PAGE_SIZE;
            page      = openMetadataStore.getRelatedMetadataElements(folderGUID,
                                                                     1,
                                                                     OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                                     startFrom,
                                                                     PAGE_SIZE);
        }

        return latestProposal;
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
     * Return the directory that an annotation describes.
     *
     * @param openMetadataStore access to open metadata
     * @param annotationGUID unique identifier of the annotation
     * @return the directory, or null if the annotation does not describe one
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private OpenMetadataElement getDescribedFolder(OpenMetadataStore openMetadataStore,
                                                   String            annotationGUID) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        RelatedMetadataElementList describedElements = openMetadataStore.getRelatedMetadataElements(annotationGUID,
                                                                                                    2,
                                                                                                    OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                                    0,
                                                                                                    PAGE_SIZE);

        if ((describedElements != null) && (describedElements.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : describedElements.getElementList())
            {
                if ((relatedElement != null) &&
                    (relatedElement.getElement() != null) &&
                    (propertyHelper.isTypeOf(relatedElement.getElement(), OpenMetadataType.FILE_FOLDER.typeName)))
                {
                    return relatedElement.getElement();
                }
            }
        }

        return null;
    }


    /**
     * Log that no layout was adopted for an element.
     *
     * @param elementGUID unique identifier of the directory or annotation
     * @param guard guard that describes why
     * @param reason reason for the audit log
     * @return the guard
     */
    private AdoptDirectoryLayoutGuard notAdopted(String                    elementGUID,
                                                 AdoptDirectoryLayoutGuard guard,
                                                 String                    reason)
    {
        final String methodName = "notAdopted";

        logRecord(methodName, SurveyServiceAuditCode.LAYOUT_NOT_ADOPTED.getMessageDefinition(governanceServiceName,
                                                                                             elementGUID,
                                                                                             guard.getName(),
                                                                                             reason));

        return guard;
    }


    /**
     * Record the result of the governance action.
     *
     * @param guard guard to return
     * @param newActionTargets elements created (may be null)
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void complete(AdoptDirectoryLayoutGuard guard,
                          List<NewActionTarget>     newActionTargets) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        List<String> outputGuards = new ArrayList<>();

        outputGuards.add(guard.getName());

        CompletionStatus completionStatus = guard.getCompletionStatus();

        governanceContext.recordCompletionStatus(completionStatus,
                                                 outputGuards,
                                                 null,
                                                 ((newActionTargets == null) || (newActionTargets.isEmpty())) ? null : newActionTargets,
                                                 guard.getDescription());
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
     * Return the value of a property from the request parameters or, if it is not set there, the
     * configuration properties.  A blank value is treated as not set.
     *
     * @param propertyName name of the property
     * @return trimmed property value or null
     */
    private String getNonBlankProperty(String propertyName)
    {
        String propertyValue = super.getProperty(propertyName, null);

        if ((propertyValue == null) || (propertyValue.isBlank()))
        {
            return null;
        }

        return propertyValue.trim();
    }
}
