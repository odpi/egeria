/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.samples.governanceactions.clinicaltrials;

import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.apache.commons.io.FileUtils;
import org.odpi.openmetadata.adapters.connectors.governanceactions.provisioning.MoveCopyFileRequestParameter;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.BasicFilesMonitoringConfigurationProperty;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.*;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.opengovernance.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.ContextEventProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.samples.governanceactions.clinicaltrials.metadata.ClinicalTrialSolutionComponent;
import org.odpi.openmetadata.samples.governanceactions.ffdc.GovernanceActionSamplesAuditCode;
import org.odpi.openmetadata.samples.governanceactions.ffdc.GovernanceActionSamplesErrorCode;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Responsible for setting up the landing area and associated listeners for a new hospital joining a clinical trial.
 * This includes:
 * <ul>
 *     <li>Create a new directory for the incoming files in the landing area.</li>
 *     <li>Creating the file folder for this directory.</li>
 *     <li>Adding a catalog target to the landing area integration connector to catalog new files in the landing area.</li>
 *     <li>Adding a watchdog process to monitor for newly catalogued files in the landing area and initiate the onboarding process.</li>
 * </ul>
 */
public class CocoClinicalTrialHospitalOnboardingService extends CocoClinicalTrialBaseService
{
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

        String clinicalTrialId                  = null;
        String clinicalTrialName                = null;
        String clinicalTrialProjectGUID         = null;
        String hospitalGUID                     = null;
        String hospitalName                     = null;
        String landingAreaDirectoryTemplateGUID = null;
        String landingAreaFileTemplateGUID      = null;
        String landingAreaPathName              = null;
        String dataLakePathName                 = null;
        String dataLakeFileTemplateGUID         = null;
        String integrationConnectorGUID         = null;
        String onboardingProcessGUID            = null;
        String stewardGUID                      = null;
        String hospitalCertificationTypeGUID    = null;
        String dataQualityCertificationTypeGUID = null;
        String informationSupplyChainGUID       = null;
        String validatedWeeklyFilesDataSetGUID  = null;

        List<String>              outputGuards = new ArrayList<>();
        CompletionStatus          completionStatus;
        AuditLogMessageDefinition messageDefinition = null;

        try
        {
            /*
             * Retrieve the values needed from the action targets.
             */
            if (governanceContext.getActionTargetElements() != null)
            {
                for (ActionTargetElement actionTargetElement : governanceContext.getActionTargetElements())
                {
                    if (actionTargetElement != null)
                    {
                        if (CocoClinicalTrialActionTarget.PROJECT.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            clinicalTrialProjectGUID = actionTargetElement.getTargetElement().getElementGUID();

                            clinicalTrialId = propertyHelper.getStringProperty(actionTargetElement.getActionTargetName(),
                                                                               OpenMetadataProperty.IDENTIFIER.name,
                                                                               actionTargetElement.getTargetElement().getElementProperties(),
                                                                               methodName);
                            clinicalTrialName = propertyHelper.getStringProperty(actionTargetElement.getActionTargetName(),
                                                                                 OpenMetadataProperty.DISPLAY_NAME.name,
                                                                                 actionTargetElement.getTargetElement().getElementProperties(),
                                                                                 methodName);
                        }
                        else if (CocoClinicalTrialActionTarget.HOSPITAL.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            hospitalName = propertyHelper.getStringProperty(actionTargetElement.getActionTargetName(),
                                                                            OpenMetadataProperty.DISPLAY_NAME.name,
                                                                            actionTargetElement.getTargetElement().getElementProperties(),
                                                                            methodName);
                            hospitalGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.LANDING_AREA_CONNECTOR.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            integrationConnectorGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.GENERIC_ONBOARDING_PIPELINE.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            onboardingProcessGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.DATA_ENGINEER.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            stewardGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.HOSPITAL_CERTIFICATION_TYPE.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            hospitalCertificationTypeGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.DATA_QUALITY_CERTIFICATION_TYPE.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            dataQualityCertificationTypeGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.INFORMATION_SUPPLY_CHAIN.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            informationSupplyChainGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                        else if (CocoClinicalTrialActionTarget.VALIDATED_WEEKLY_FILES_DATA_SET.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            validatedWeeklyFilesDataSetGUID = actionTargetElement.getTargetElement().getElementGUID();
                        }
                    }
                }
            }

            /*
             * Retrieve the template information from the request parameters
             */
            if (governanceContext.getRequestParameters() != null)
            {
                landingAreaDirectoryTemplateGUID = governanceContext.getRequestParameters().get(CocoClinicalTrialRequestParameter.LANDING_AREA_DIRECTORY_TEMPLATE.getName());
                landingAreaPathName = governanceContext.getRequestParameters().get(CocoClinicalTrialRequestParameter.LANDING_AREA_DIRECTORY_PATH_NAME.getName());
                landingAreaFileTemplateGUID = governanceContext.getRequestParameters().get(CocoClinicalTrialRequestParameter.LANDING_AREA_FILE_TEMPLATE.getName());
                dataLakeFileTemplateGUID = governanceContext.getRequestParameters().get(CocoClinicalTrialRequestParameter.DATA_LAKE_FILE_TEMPLATE.getName());

                /*
                 * These value are passed on - they are extracted here to provide validation.
                 */
                dataLakePathName = governanceContext.getRequestParameters().get(MoveCopyFileRequestParameter.DESTINATION_DIRECTORY.getName());
            }

            if (clinicalTrialId == null || clinicalTrialName == null || hospitalName == null ||
                clinicalTrialId.isBlank() || clinicalTrialName.isBlank() || hospitalName.isBlank() ||
                    landingAreaFileTemplateGUID==null || landingAreaFileTemplateGUID.isBlank() ||
                    landingAreaDirectoryTemplateGUID==null || landingAreaDirectoryTemplateGUID.isBlank() ||
                    landingAreaPathName==null || landingAreaPathName.isBlank() ||
                    dataLakePathName == null || dataLakePathName.isBlank() ||
                    dataLakeFileTemplateGUID == null || dataLakeFileTemplateGUID.isBlank() ||
                    onboardingProcessGUID == null ||
                    stewardGUID == null ||
                    informationSupplyChainGUID == null ||
                    integrationConnectorGUID == null ||
                    hospitalCertificationTypeGUID == null ||
                    dataQualityCertificationTypeGUID == null  ||
                    validatedWeeklyFilesDataSetGUID == null)
            {

                if ((clinicalTrialId == null) || (clinicalTrialId.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialPlaceholderProperty.CLINICAL_TRIAL_ID.getName());
                }
                else if ((clinicalTrialName == null) || (clinicalTrialName.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialPlaceholderProperty.CLINICAL_TRIAL_NAME.getName());
                }
                else if ((hospitalName == null) || (hospitalName.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialPlaceholderProperty.HOSPITAL_NAME.getName());
                }
                else if ((landingAreaFileTemplateGUID == null) || (landingAreaFileTemplateGUID.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialRequestParameter.LANDING_AREA_FILE_TEMPLATE.getName());
                }
                else if ((landingAreaDirectoryTemplateGUID == null) || (landingAreaDirectoryTemplateGUID.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialRequestParameter.LANDING_AREA_DIRECTORY_TEMPLATE.getName());
                }
                else if ((landingAreaPathName == null) || (landingAreaPathName.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialRequestParameter.LANDING_AREA_DIRECTORY_PATH_NAME.getName());
                }
                else if ((dataLakeFileTemplateGUID == null) || (dataLakeFileTemplateGUID.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialRequestParameter.DATA_LAKE_FILE_TEMPLATE.getName());
                }
                else if ((dataLakePathName == null) || (dataLakePathName.isBlank()))
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            MoveCopyFileRequestParameter.DESTINATION_DIRECTORY.getName());
                }
                else if (onboardingProcessGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.GENERIC_ONBOARDING_PIPELINE.getName());
                }
                else if (stewardGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.DATA_ENGINEER.getName());
                }
                else if (informationSupplyChainGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.INFORMATION_SUPPLY_CHAIN.getName());
                }
                else if (integrationConnectorGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.LANDING_AREA_CONNECTOR.getName());
                }
                else if (hospitalCertificationTypeGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.HOSPITAL_CERTIFICATION_TYPE.getName());
                }
                else if (dataQualityCertificationTypeGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.DATA_QUALITY_CERTIFICATION_TYPE.getName());
                }
                else if (validatedWeeklyFilesDataSetGUID == null)
                {
                    messageDefinition = GovernanceActionSamplesAuditCode.MISSING_VALUE.getMessageDefinition(governanceServiceName,
                                                                                                            CocoClinicalTrialActionTarget.VALIDATED_WEEKLY_FILES_DATA_SET.getName());
                }

                completionStatus = CocoClinicalTrialGuard.MISSING_INFO.getCompletionStatus();
                outputGuards.add(CocoClinicalTrialGuard.MISSING_INFO.getName());
            }
            else
            {
                String informationSupplyChainQualifiedName = super.getInformationSupplyChainQualifiedName(informationSupplyChainGUID);

                /*
                 * Ensure that the hospital has approval to be a part of this clinical trial.
                 */
                PersonContactDetails hospitalContactDetails = checkHospitalCertification(clinicalTrialProjectGUID,
                                                                                         clinicalTrialName,
                                                                                         hospitalGUID,
                                                                                         hospitalName,
                                                                                         hospitalCertificationTypeGUID,
                                                                                         stewardGUID);


                String landingAreaFolderGUID = catalogLandingAreaFolder(hospitalName,
                                                                        landingAreaPathName,
                                                                        landingAreaDirectoryTemplateGUID,
                                                                        clinicalTrialProjectGUID,
                                                                        clinicalTrialName,
                                                                        clinicalTrialId.toLowerCase());

                addSolutionComponentImplementedByRelationship(ClinicalTrialSolutionComponent.HOSPITAL_LANDING_AREA_FOLDER.getGUID(), landingAreaFolderGUID, informationSupplyChainQualifiedName, "Supports clinical trial " + clinicalTrialId);
                this.createLineageRelationshipIfAbsent(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName,
                                                       hospitalGUID,
                                                       informationSupplyChainQualifiedName,
                                                       "publish weekly measurements",
                                                       "A csv file containing the patient measurements for this week is sent from the hospital to the landing area folder.",
                                                       null,
                                                       null,
                                                       null,
                                                       null,
                                                       null,
                                                       null,
                                                       landingAreaFolderGUID);

                /*
                 * These templates have the project and hospital information filled out, leaving specifics
                 * for the files to be filled out by the integration connector.
                 */
                String hospitalLandingAreaTemplateGUID = this.createTemplate(landingAreaFileTemplateGUID,
                                                                             "landing area file",
                                                                             hospitalName,
                                                                             clinicalTrialId,
                                                                             clinicalTrialName,
                                                                             hospitalContactDetails,
                                                                             clinicalTrialProjectGUID);

                String hospitalDataLakeTemplateGUID = this.createTemplate(dataLakeFileTemplateGUID,
                                                                          "data lake file",
                                                                          hospitalName,
                                                                          clinicalTrialId,
                                                                          clinicalTrialName,
                                                                          hospitalContactDetails,
                                                                          clinicalTrialProjectGUID);

                /*
                 * Move/Copy File is passed the data lake template's qualified name.
                 */
                String hospitalDataLakeTemplateName = this.getTemplateQualifiedName(hospitalDataLakeTemplateGUID);

                /*
                 * Create the physical folder
                 */
                this.provisionLandingFolder(landingAreaPathName);

                String newFileProcessName = this.createNewFileProcess(onboardingProcessGUID,
                                                                      clinicalTrialId,
                                                                      clinicalTrialName,
                                                                      clinicalTrialProjectGUID,
                                                                      hospitalName,
                                                                      stewardGUID,
                                                                      hospitalDataLakeTemplateName,
                                                                      dataQualityCertificationTypeGUID,
                                                                      integrationConnectorGUID,
                                                                      informationSupplyChainQualifiedName,
                                                                      validatedWeeklyFilesDataSetGUID);

                /*
                 * Create the context event for the data lake folder
                 */
                this.addContextEventToDataLakeFolder(dataLakePathName, clinicalTrialProjectGUID, clinicalTrialId, clinicalTrialName, hospitalName);

                /*
                 * Add the catalog target for the new landing are folder and template.
                 */
                this.startMonitoringLandingArea(landingAreaFolderGUID,
                                                integrationConnectorGUID,
                                                hospitalLandingAreaTemplateGUID,
                                                hospitalName,
                                                clinicalTrialId,
                                                clinicalTrialName,
                                                newFileProcessName);

                addSolutionComponentImplementedByRelationship(ClinicalTrialSolutionComponent.LANDING_FOLDER_CATALOGUER.getGUID(), integrationConnectorGUID, informationSupplyChainQualifiedName, "Supports clinical trial " + clinicalTrialId);
                this.createLineageRelationshipIfAbsent(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName,
                                                       landingAreaFolderGUID,
                                                       informationSupplyChainQualifiedName,
                                                       "new file notification",
                                                       "The arrival of a new file creates a notification that is sent to the integration connector.",
                                                       null,
                                                       null,
                                                       null,
                                                       null,
                                                       null,
                                                       null,
                                                       integrationConnectorGUID);

                completionStatus = CocoClinicalTrialGuard.SET_UP_COMPLETE.getCompletionStatus();
                outputGuards.add(CocoClinicalTrialGuard.SET_UP_COMPLETE.getName());
            }

            if (messageDefinition != null)
            {
                logRecord(methodName, messageDefinition);
            }

            governanceContext.recordCompletionStatus(completionStatus, outputGuards, null, null, messageDefinition);
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (OMFCheckedExceptionBase error)
        {
            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(GovernanceActionSamplesErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                           error.getClass().getName(),
                                                                                                                           error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Set up a context event for the destination folder to indicate that data is coming from a new source.
     *
     * @param dataLakePathName directory name where the data will be located.
     * @param clinicalTrialGUID unique identifier of the clinical trial (project) element
     * @param clinicalTrialId clinical trial identifier
     * @param clinicalTrialName clinical trial name
     * @param hospitalName name of the newly certified hospital
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private void addContextEventToDataLakeFolder(String              dataLakePathName,
                                                 String              clinicalTrialGUID,
                                                 String              clinicalTrialId,
                                                 String              clinicalTrialName,
                                                 String              hospitalName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        final String methodName = "addContextEventToDataLakeFolder";
        final String parameterName = "dataLakePathName";
        final String parameterName2 = "clinicalTrialGUID";
        final String parameterName3 = "clinicalTrialId";
        final String parameterName4 = "clinicalTrialName";
        final String parameterName5 = "hospitalName";
        propertyHelper.validateMandatoryName(dataLakePathName, parameterName, methodName);
        propertyHelper.validateGUID(clinicalTrialGUID, parameterName2, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialId, parameterName3, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialName, parameterName4, methodName);
        propertyHelper.validateMandatoryName(hospitalName, parameterName5, methodName);

        String dataLakeFolderGUID = governanceContext.getOpenMetadataStore().getMetadataElementGUIDByUniqueName(dataLakePathName, OpenMetadataProperty.PATH_NAME.name);
        String contextEventName   = "Hospital " + hospitalName + " ready to onboard data into clinical trial " + clinicalTrialId + ": " + clinicalTrialName;

        if ((dataLakeFolderGUID != null) && (this.getElementGUIDByQualifiedName("ContextEvent:" + contextEventName) == null))
        {
            RelatedMetadataElement validDataSetCollection = governanceContext.getOpenMetadataStore().getRelatedMetadataElement(dataLakeFolderGUID, 2, OpenMetadataType.PROCESS_CALL_RELATIONSHIP.typeName, null);

            Map<String, RelationshipProperties> effectedDataSources    = new HashMap<>();
            ContextEventProperties                  contextEventProperties = new ContextEventProperties();

            contextEventProperties.setQualifiedName("ContextEvent:" + contextEventName);
            contextEventProperties.setDisplayName(contextEventName);
            contextEventProperties.setEventEffect("Data from a new hospital will be incorporated in the measurements data sets.");
            contextEventProperties.setCategory("NewDataFeed");
            contextEventProperties.setActualStartDate(new Date());

            effectedDataSources.put(dataLakeFolderGUID, new RelationshipProperties());
            if (validDataSetCollection != null)
            {
                effectedDataSources.put(validDataSetCollection.getElement().getElementGUID(), new RelationshipBeanProperties());
            }

            governanceContext.registerContextEvent(clinicalTrialGUID,
                                                   null,
                                                   contextEventProperties,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   effectedDataSources,
                                                   null);
        }
    }


    /**
     * Ensure that the hospital is certified.  Begin at the node that represents the hospital and retrieve the
     * certification relationships it has.  For each certification navigate to
     *
     * @param projectGUID the unique identifier of the clinical trail project
     * @param clinicalTrialName name of the clinical trial
     * @param hospitalGUID the unique identifier of the hospital
     * @param hospitalName name of the hospital
     * @param certificationTypeGUID optional GUID for the certification type
     * @param stewardGUID unique identifier of the steward
     * @return details of the hospital contact extracted from the certification; neve null - but email can be null
     * @throws ConnectorCheckedException no certification
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private PersonContactDetails checkHospitalCertification(String projectGUID,
                                                            String clinicalTrialName,
                                                            String hospitalGUID,
                                                            String hospitalName,
                                                            String certificationTypeGUID,
                                                            String stewardGUID) throws ConnectorCheckedException,
                                                                                       InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        final String methodName = "checkHospitalCertification";
        final String parameterName1 = "projectGUID";
        final String parameterName2 = "clinicalTrialName";
        final String parameterName3 = "hospitalGUID";
        final String parameterName4 = "hospitalName";
        final String parameterName5 = "certificationTypeGUID";
        final String parameterName6 = "stewardGUID";

        propertyHelper.validateGUID(projectGUID, parameterName1, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialName, parameterName2, methodName);
        propertyHelper.validateGUID(hospitalGUID, parameterName3, methodName);
        propertyHelper.validateMandatoryName(hospitalName, parameterName4, methodName);
        propertyHelper.validateGUID(certificationTypeGUID, parameterName5, methodName);
        propertyHelper.validateGUID(stewardGUID, parameterName6, methodName);

        PersonContactDetails custodianContactDetails = null;

        int startFrom = 0;
        RelatedMetadataElementList certifications = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(hospitalGUID,
                                                                                                                        1,
                                                                                                                        OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName,
                                                                                                                        startFrom,
                                                                                                                        governanceContext.getOpenMetadataStore().getMaxPagingSize());

        while ((certifications != null) && (certifications.getElementList() != null))
        {
            for (RelatedMetadataElement certification : certifications.getElementList())
            {
                if (certification != null)
                {
                    if ((certificationTypeGUID == null) || (certificationTypeGUID.equals(certification.getElement().getElementGUID())))
                    {
                        /*
                         * First check it is an active certification.
                         */
                        Date startDate = propertyHelper.getDateProperty(governanceServiceName,
                                                                        OpenMetadataProperty.COVERAGE_START.name,
                                                                        certification.getRelationshipProperties(),
                                                                        methodName);
                        Date endDate = propertyHelper.getDateProperty(governanceServiceName,
                                                                      OpenMetadataProperty.COVERAGE_END.name,
                                                                      certification.getRelationshipProperties(),
                                                                      methodName);

                        String hospitalContactGUID = propertyHelper.getStringProperty(governanceServiceName,
                                                                                      OpenMetadataProperty.RECIPIENT.name,
                                                                                      certification.getRelationshipProperties(),
                                                                                      methodName);

                        String custodianGUID = propertyHelper.getStringProperty(governanceServiceName,
                                                                                OpenMetadataProperty.CUSTODIAN.name,
                                                                                certification.getRelationshipProperties(),
                                                                                methodName);

                        PersonContactDetails hospitalContactDetails = super.getContactDetailsForPersonGUID(hospitalContactGUID);

                        if (custodianGUID != null)
                        {
                            custodianContactDetails = super.getContactDetailsForPersonGUID(custodianGUID);
                        }

                        if ((startDate != null) && (endDate == null))
                        {
                            /*
                             * Now check it is the certification for the right project.
                             */
                            int projectStartFrom = 0;
                            RelatedMetadataElementList projects = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(certification.getElement().getElementGUID(),
                                                                                                                                        1,
                                                                                                                                        OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                                                                                                                        projectStartFrom,
                                                                                                                                        governanceContext.getMaxPageSize());
                            while ((projects != null) && (projects.getElementList() != null))
                            {
                                for (RelatedMetadataElement project : projects.getElementList())
                                {
                                    if (project != null)
                                    {
                                        if (projectGUID.equals(project.getElement().getElementGUID()))
                                        {
                                            /*
                                             * Hospital has correct certification.
                                             */
                                            logRecord(methodName,
                                                      GovernanceActionSamplesAuditCode.CERTIFIED_HOSPITAL.getMessageDefinition(governanceServiceName,
                                                                                                                               hospitalName,
                                                                                                                               hospitalGUID,
                                                                                                                               clinicalTrialName,
                                                                                                                               projectGUID));
                                            return hospitalContactDetails;
                                        }
                                    }
                                }

                                projectStartFrom = projectStartFrom + governanceContext.getMaxPageSize();

                                projects = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(certification.getElement().getElementGUID(),
                                                                                                               2,
                                                                                                               OpenMetadataType.SCOPED_BY_RELATIONSHIP.typeName,
                                                                                                               projectStartFrom,
                                                                                                               governanceContext.getMaxPageSize());
                            }
                        }
                    }
                }
            }

            startFrom = startFrom + governanceContext.getMaxPageSize();
            certifications = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(hospitalGUID,
                                                                                                 1,
                                                                                                 OpenMetadataType.CERTIFICATION_TYPE.typeName,
                                                                                                 startFrom,
                                                                                                 governanceContext.getOpenMetadataStore().getMaxPagingSize());
        }

        PersonContactDetails stewardContactDetails = super.getContactDetailsForPersonGUID(stewardGUID);

        if (stewardContactDetails != null)
        {
            /*
             * The hospital is part of the project but has not completed its certification process.
             */
            if (custodianContactDetails != null)
            {
                String title        = "Set up of onboarding pipeline for hospital " + hospitalName + "(" + hospitalGUID + ") failed because this hospital is not certified for project " + clinicalTrialName + "(" + projectGUID + ")";
                String instructions = "Contact the clinical records clerk for this project to resolve the certification status of the hospital.  Once it is resolved, rerun this onboarding process.";
                instructions = instructions + "\n\n Contact Details:\n\n * Name: " + custodianContactDetails.contactName + "\n * Email: " + custodianContactDetails.contactEmail + "\n * GUID: " + custodianContactDetails.personGUID;

                governanceContext.openToDo("From " + governanceServiceName + "::" + connectorInstanceId + " to " + stewardGUID,
                                           title,
                                           instructions,
                                           "Clinical Trial Action",
                                           1,
                                           null,
                                           stewardGUID,
                                           hospitalGUID,
                                           CocoClinicalTrialActionTarget.HOSPITAL.getName());

                instructions = "Determine whether this hospital is to be included in the clinical trial.  If it is to be included, review the certification status and contact the hospital to complete the certification process.  Contact the steward to keep them informed of the hospital's status";
                instructions = instructions + "\n\n Contact Details for Steward:\n\n * Name: " + stewardContactDetails.contactName + "\n * Email: " + stewardContactDetails.contactEmail + "\n * GUID: " + stewardContactDetails.personGUID;

                governanceContext.openToDo("From " + governanceServiceName + "::" + connectorInstanceId + " to " + custodianContactDetails.personGUID,
                                           title,
                                           instructions,
                                           "Clinical Trial Action",
                                           1,
                                           null,
                                           custodianContactDetails.personGUID,
                                           hospitalGUID,
                                           CocoClinicalTrialActionTarget.HOSPITAL.getName());
            }
            else
            {
                /*
                 * The hospital is not part of the clinical trial.
                 */
                String title        = "Set up of onboarding pipeline for hospital " + hospitalName + "(" + hospitalGUID + ") failed because this hospital is not nominated for project " + clinicalTrialName + "(" + projectGUID + ")";
                String instructions = "Check with the clinical records clerk if you think this hospital should be included in the clinical trial.  Otherwise ignore this message.";

                governanceContext.openToDo("From " + governanceServiceName + "::" + connectorInstanceId + " to " + stewardGUID,
                                           title,
                                           instructions,
                                           "Clinical Trial Action",
                                           1,
                                           null,
                                           stewardGUID,
                                           hospitalGUID,
                                           CocoClinicalTrialActionTarget.HOSPITAL.getName());
            }
        }

        throw new ConnectorCheckedException(GovernanceActionSamplesErrorCode.UNCERTIFIED_HOSPITAL.getMessageDefinition(governanceServiceName,
                                                                                                                       hospitalName,
                                                                                                                       hospitalGUID,
                                                                                                                       clinicalTrialName,
                                                                                                                       projectGUID),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * Create a FileFolder for the hospital landing are.
     *
     * @param hospitalName name of hospital
     * @param landingAreaPathName path name for the landing area
     * @param landingAreaDirectoryTemplateGUID template to use
     * @param topLevelProjectGUID unique identifier for the top level project - used as a search scope
     * @return unique identifier of the landing area
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private String catalogLandingAreaFolder(String hospitalName,
                                            String landingAreaPathName,
                                            String landingAreaDirectoryTemplateGUID,
                                            String topLevelProjectGUID,
                                            String topLevelProjectName,
                                            String topLevelProjectFolderName) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName = "catalogLandingAreaFolder";
        final String parameterName1 = "hospitalName";
        final String parameterName2 = "landingAreaPathName";
        final String parameterName3 = "landingAreaDirectoryTemplateGUID";
        final String parameterName4 = "topLevelProjectGUID";
        final String parameterName5 = "topLevelProjectName";
        final String parameterName6 = "topLevelProjectFolderName";

        propertyHelper.validateMandatoryName(hospitalName, parameterName1, methodName);
        propertyHelper.validateMandatoryName(landingAreaPathName, parameterName2, methodName);
        propertyHelper.validateGUID(landingAreaDirectoryTemplateGUID, parameterName3, methodName);
        propertyHelper.validateGUID(topLevelProjectGUID, parameterName4, methodName);
        propertyHelper.validateMandatoryName(topLevelProjectName, parameterName5, methodName);
        propertyHelper.validateMandatoryName(topLevelProjectFolderName, parameterName6, methodName);

        Map<String, String> placeholderPropertyValues = new HashMap<>();

        placeholderPropertyValues.put(PlaceholderProperty.DIRECTORY_PATH_NAME.getName(), landingAreaPathName);
        placeholderPropertyValues.put(PlaceholderProperty.DIRECTORY_ADDRESS.getName(), landingAreaPathName);
        placeholderPropertyValues.put(PlaceholderProperty.DIRECTORY_NAME.getName(), topLevelProjectFolderName);
        placeholderPropertyValues.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), "V1.0");
        placeholderPropertyValues.put(PlaceholderProperty.FILE_SYSTEM_NAME.getName(), "");
        placeholderPropertyValues.put(PlaceholderProperty.DESCRIPTION.getName(), "Landing Area folder for " + hospitalName + "'s " + topLevelProjectName + ".");
        placeholderPropertyValues.put(PlaceholderProperty.DEPLOYED_IMPLEMENTATION_TYPE.getName(), DeployedImplementationType.DATA_FOLDER.getDeployedImplementationType());

        return governanceContext.getOpenMetadataStore().getMetadataElementFromTemplate(OpenMetadataType.DATA_FOLDER.typeName,
                                                                                       null,
                                                                                       true,
                                                                                       Collections.singletonList(topLevelProjectGUID),
                                                                                       null,
                                                                                       null,
                                                                                       landingAreaDirectoryTemplateGUID,
                                                                                       null,
                                                                                       null,
                                                                                       placeholderPropertyValues,
                                                                                       null,
                                                                                       null,
                                                                                       null,
                                                                                       true);

    }


    /**
     * Create a new template that partially fills out the placeholder properties with the clinical trial and
     * hospital information.  The placeholder properties left to fill out are FILE_PATH_NAME, FILE_NAME and
     * RECEIVED_DATE.
     *
     * @param rawTemplateGUID unique identifier of the raw template
     * @param templateType type of template
     * @param hospitalName name of hospital
     * @param clinicalTrialId business identifier of the clinical trial project
     * @param clinicalTrialName display name of the project
     * @param hospitalContactDetails name and email of the person from the hospital that is the hospital's coordinator for the trial
     * @param topLevelProjectGUID unique identifier for the top level project - used as a search scope
     * @return unique identifier of the template
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private String createTemplate(String               rawTemplateGUID,
                                  String               templateType,
                                  String               hospitalName,
                                  String               clinicalTrialId,
                                  String               clinicalTrialName,
                                  PersonContactDetails hospitalContactDetails,
                                  String               topLevelProjectGUID) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName = "createTemplate";
        final String parameterName1 = "rawTemplateGUID";
        final String parameterName2 = "templateType";
        final String parameterName3 = "hospitalName";
        final String parameterName4 = "clinicalTrialId";
        final String parameterName5 = "clinicalTrialName";
        final String parameterName6 = "hospitalContactDetails";
        final String parameterName7 = "topLevelProjectGUID";

        propertyHelper.validateGUID(rawTemplateGUID, parameterName1, methodName);
        propertyHelper.validateMandatoryName(templateType, parameterName2, methodName);
        propertyHelper.validateMandatoryName(hospitalName, parameterName3, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialId, parameterName4, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialName, parameterName5, methodName);
        propertyHelper.validateObject(hospitalContactDetails, parameterName6, methodName);
        propertyHelper.validateGUID(topLevelProjectGUID, parameterName7, methodName);

        Map<String, String> placeholderProperties = new HashMap<>();

        placeholderProperties.put(CocoClinicalTrialPlaceholderProperty.CLINICAL_TRIAL_ID.getName(), clinicalTrialId);
        placeholderProperties.put(CocoClinicalTrialPlaceholderProperty.CLINICAL_TRIAL_NAME.getName(), clinicalTrialName);
        placeholderProperties.put(CocoClinicalTrialPlaceholderProperty.HOSPITAL_NAME.getName(), hospitalName);
        placeholderProperties.put(CocoClinicalTrialPlaceholderProperty.CONTACT_NAME.getName(), hospitalContactDetails.contactName);
        placeholderProperties.put(CocoClinicalTrialPlaceholderProperty.CONTACT_EMAIL.getName(), hospitalContactDetails.contactEmail);

        String templateGUID = governanceContext.getOpenMetadataStore().getMetadataElementFromTemplate(OpenMetadataType.CSV_FILE.typeName,
                                                                                                      null,
                                                                                                      true,
                                                                                                      Collections.singletonList(topLevelProjectGUID),
                                                                                                      null,
                                                                                                      null,
                                                                                                      rawTemplateGUID,
                                                                                                      null,
                                                                                                      null,
                                                                                                      placeholderProperties,
                                                                                                      null,
                                                                                                      null,
                                                                                                      null,
                                                                                                      true);

        /*
         * getMetadataElementFromTemplate returns the existing element if an earlier run created it, and that
         * element is already classified as a template.
         */
        if (! this.isClassified(templateGUID, OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName))
        {
            ElementProperties classificationProperties = propertyHelper.addStringProperty(null, OpenMetadataProperty.DISPLAY_NAME.name, clinicalTrialId + " specialized " + templateType + " template for " + hospitalName + " hospital");

            governanceContext.getOpenMetadataStore().classifyMetadataElementInStore(templateGUID,
                                                                                    OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName,
                                                                                    governanceContext.getOpenMetadataStore().getMetadataSourceOptions(),
                                                                                    new NewElementProperties(classificationProperties));
        }

        return templateGUID;
    }


    /**
     * Return the qualified name of a template.  Some governance services, such as Move/Copy File, are
     * passed the template's qualified name rather than its unique identifier.
     *
     * @param templateGUID unique identifier of the template
     * @return qualified name
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    private String getTemplateQualifiedName(String templateGUID) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName = "getTemplateQualifiedName";

        OpenMetadataElement templateElement = governanceContext.getOpenMetadataStore().getMetadataElementByGUID(templateGUID);

        return propertyHelper.getStringProperty(templateGUID,
                                                OpenMetadataProperty.QUALIFIED_NAME.name,
                                                templateElement.getElementProperties(),
                                                methodName);
    }


    /**
     * Create a new process for onboarding files from a specific hospital.  This is effectively a facade that
     * adds the specific action targets and templates (request parameters) for the hospital.
     *
     * @param onboardingProcessGUID unique identifier of the generic process
     * @param clinicalTrialId identifier of the clinical trial
     * @param clinicalTrialName name of the clinical trial
     * @param clinicalTrialGUID project GUID
     * @param hospitalName name of hospital
     * @param stewardGUID unique identifier of the steward for the project
     * @param dataLakeTemplateName qualified name
     * @param dataQualityCertificationType certification type used in quality analysis
     * @param integrationConnectorGUID unique identifier of the integration connector
     * @param informationSupplyChainQualifiedName the supply chain
     * @param validatedWeeklyFilesDataSetGUID data set vor validated files
     * @return qualified name of the process
     */
    private String createNewFileProcess(String onboardingProcessGUID,
                                        String clinicalTrialId,
                                        String clinicalTrialName,
                                        String clinicalTrialGUID,
                                        String hospitalName,
                                        String stewardGUID,
                                        String dataLakeTemplateName,
                                        String dataQualityCertificationType,
                                        String integrationConnectorGUID,
                                        String informationSupplyChainQualifiedName,
                                        String validatedWeeklyFilesDataSetGUID) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        final String methodName = "createNewFileProcess";
        final String parameterName1 = "onboardingProcessGUID";
        final String parameterName2 = "clinicalTrialId";
        final String parameterName3 = "clinicalTrialName";
        final String parameterName4 = "clinicalTrialGUID";
        final String parameterName5 = "hospitalName";
        final String parameterName6 = "stewardGUID";
        final String parameterName7 = "dataLakeTemplateName";
        final String parameterName8 = "dataQualityCertificationType";
        final String parameterName9 = "integrationConnectorGUID";
        final String parameterName10 = "informationSupplyChainQualifiedName";
        final String parameterName11 = "validatedWeeklyFilesDataSetGUID";

        propertyHelper.validateGUID(onboardingProcessGUID, parameterName1, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialId, parameterName2, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialName, parameterName3, methodName);
        propertyHelper.validateGUID(clinicalTrialGUID, parameterName4, methodName);
        propertyHelper.validateMandatoryName(hospitalName, parameterName5, methodName);
        propertyHelper.validateGUID(stewardGUID, parameterName6, methodName);
        propertyHelper.validateMandatoryName(dataLakeTemplateName, parameterName7, methodName);
        propertyHelper.validateMandatoryName(dataQualityCertificationType, parameterName8, methodName);
        propertyHelper.validateGUID(integrationConnectorGUID, parameterName9, methodName);
        propertyHelper.validateMandatoryName(informationSupplyChainQualifiedName, parameterName10, methodName);
        propertyHelper.validateGUID(validatedWeeklyFilesDataSetGUID, parameterName11, methodName);

        String processQualifiedName = "Coco::GovernanceActionProcess::" + clinicalTrialId + "::" + hospitalName + "::WeeklyMeasurements::Onboarding";

        OpenMetadataElement genericProcess = governanceContext.getOpenMetadataStore().getMetadataElementByGUID(onboardingProcessGUID);

        if (genericProcess != null)
        {
            String processGUID = this.getElementGUIDByQualifiedName(processQualifiedName);

            if (processGUID == null)
            {
                processGUID = governanceContext.createGovernanceActionProcess(OpenMetadataType.PROVISIONING_ACTION_PROCESS.typeName,
                                                                              processQualifiedName,
                                                                              "Onboard " + hospitalName + " Landing Area Files for " + clinicalTrialName,
                                                                              null,
                                                                              null,
                                                                              Collections.singletonList(clinicalTrialGUID));
            }

            addSolutionComponentImplementedByRelationship(ClinicalTrialSolutionComponent.WEEKLY_MEASUREMENTS_ONBOARDING_PIPELINE.getGUID(), processGUID, informationSupplyChainQualifiedName, "Supports clinical trial " + clinicalTrialId);
            this.createLineageRelationshipIfAbsent(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName,
                                                   integrationConnectorGUID,
                                                   informationSupplyChainQualifiedName,
                                                   "new file trigger",
                                                   "The arrival of a new file creates an instance of the onboarding pipeline process.",
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   processGUID);

            this.createLineageRelationshipIfAbsent(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName,
                                                   processGUID,
                                                   informationSupplyChainQualifiedName,
                                                   "delivered validated file",
                                                   "The onboarding pipeline process copies and validates the file.",
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   validatedWeeklyFilesDataSetGUID);


            RelatedMetadataElement firstProcessStep = governanceContext.getOpenMetadataStore().getRelatedMetadataElement(onboardingProcessGUID,
                                                                                                                         1,
                                                                                                                         OpenMetadataType.GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP.typeName,
                                                                                                                         governanceContext.getOpenMetadataStore().getGetOptions());

            if (firstProcessStep != null)
            {
                ElementProperties relationshipProperties = new ElementProperties(firstProcessStep.getRelationshipProperties());

                Map<String, String> requestParameters = propertyHelper.getStringMapFromProperty(governanceServiceName,
                                                                                                OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                                                relationshipProperties,
                                                                                                methodName);
                if (requestParameters == null)
                {
                    requestParameters = new HashMap<>();
                }

                requestParameters.put(MoveCopyFileRequestParameter.TARGET_FILE_NAME_PATTERN.getName(), clinicalTrialId + "_{1, number,000000}.csv");
                requestParameters.put("publishZones", "data-lake,clinical-trials");
                requestParameters.put(MoveCopyFileRequestParameter.DESTINATION_TEMPLATE_NAME.getName(), dataLakeTemplateName);
                requestParameters.put(MoveCopyFileRequestParameter.INFORMATION_SUPPLY_CHAIN_QUALIFIED_NAME.getName(), informationSupplyChainQualifiedName);
                requestParameters.put(MoveCopyFileRequestParameter.DESTINATION_FILE_SYSTEM.getName(), "coco-data-lake");
                requestParameters.put(MoveCopyFileRequestParameter.DESTINATION_LOCAL_MOUNT_POINT.getName(), "coco-data-lake");
                requestParameters.put(MoveCopyFileRequestParameter.DESTINATION_CANONICAL_MOUNT_POINT.getName(), "/data-files");

                relationshipProperties = propertyHelper.addStringMapProperty(relationshipProperties,
                                                                             OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                             requestParameters);

                /*
                 * A process has a single first step.  The request parameters are a map, so they are not compared.
                 */
                if (this.getExistingRelationshipGUID(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP.typeName,
                                                     processGUID,
                                                     firstProcessStep.getElement().getElementGUID(),
                                                     null) == null)
                {
                    governanceContext.getOpenMetadataStore().createRelatedElementsInStore(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP.typeName,
                                                                                          processGUID,
                                                                                          firstProcessStep.getElement().getElementGUID(),
                                                                                          null,
                                                                                          null,
                                                                                          relationshipProperties);
                }

                ElementProperties actionTargetProperties = propertyHelper.addStringProperty(null,
                                                                                            OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                                            ActionTarget.STEWARD.getName());

                this.createRelationshipIfAbsent(OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                processGUID,
                                                stewardGUID,
                                                actionTargetProperties);

                actionTargetProperties = propertyHelper.addStringProperty(null,
                                                                          OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                          CocoClinicalTrialActionTarget.DATA_QUALITY_CERTIFICATION_TYPE.getName());

                this.createRelationshipIfAbsent(OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                processGUID,
                                                dataQualityCertificationType,
                                                actionTargetProperties);

                actionTargetProperties = propertyHelper.addStringProperty(null,
                                                                          OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                          ActionTarget.SPONSOR.getName());

                this.createRelationshipIfAbsent(OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                processGUID,
                                                clinicalTrialGUID,
                                                actionTargetProperties);

                actionTargetProperties = propertyHelper.addStringProperty(null,
                                                                          OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                          CocoClinicalTrialActionTarget.VALIDATED_WEEKLY_FILES_DATA_SET.getName());

                this.createRelationshipIfAbsent(OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                processGUID,
                                                validatedWeeklyFilesDataSetGUID,
                                                actionTargetProperties);
            }

            RelatedMetadataElementList actionTargetList = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(onboardingProcessGUID,
                                                                                                                              1,
                                                                                                                              OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                                                                              0,0);

            if ((actionTargetList != null) && (actionTargetList.getElementList() != null))
            {
                for (RelatedMetadataElement actionTarget : actionTargetList.getElementList())
                {
                    if (actionTarget != null)
                    {
                        String actionTargetName = propertyHelper.getStringProperty(governanceServiceName,
                                                                                   OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                                   actionTarget.getRelationshipProperties(),
                                                                                   methodName);
                        addActionTargetToProcess(processGUID, actionTargetName, actionTarget.getElement().getElementGUID());
                    }
                }
            }
        }

        return processQualifiedName;
    }


    /**
     * Add the new folder to the integration connector monitoring the landing area.
     *
     * @param folderGUID unique identifier of the folder
     * @param integrationConnectorGUID unique identifier of the integration connector that is to monitor the landing area folder.
     * @param templateGUID unique identifier of the template for the files delivered to the landing area
     * @param hospitalName hospital name
     * @param clinicalTrialId identifier of the clinical trial
     * @param clinicalTrialName name of the clinical trial
     * @param newFileProcessName qualified name of the process to onboard the files from the landing area.
     */
    private void startMonitoringLandingArea(String folderGUID,
                                            String integrationConnectorGUID,
                                            String templateGUID,
                                            String hospitalName,
                                            String clinicalTrialId,
                                            String clinicalTrialName,
                                            String newFileProcessName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        final String methodName = "startMonitoringLandingArea";
        final String parameterName1 = "folderGUID";
        final String parameterName2 = "integrationConnectorGUID";
        final String parameterName3 = "templateGUID";
        final String parameterName4 = "hospitalName";
        final String parameterName5 = "clinicalTrialId";
        final String parameterName6 = "clinicalTrialName";
        final String parameterName7 = "newFileProcessName";

        propertyHelper.validateGUID(folderGUID, parameterName1, methodName);
        propertyHelper.validateGUID(integrationConnectorGUID, parameterName2, methodName);
        propertyHelper.validateGUID(templateGUID, parameterName3, methodName);
        propertyHelper.validateMandatoryName(hospitalName, parameterName4, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialId, parameterName5, methodName);
        propertyHelper.validateMandatoryName(clinicalTrialName, parameterName6, methodName);
        propertyHelper.validateMandatoryName(newFileProcessName, parameterName7, methodName);

        CatalogTargetProperties catalogTargetProperties = new CatalogTargetProperties();

        catalogTargetProperties.setCatalogTargetName(clinicalTrialId + "::" + clinicalTrialName + "::" + hospitalName);

        /*
         * The file monitor looks up the template by the file's deployed implementation type, and expects the
         * template's unique identifier.  The weekly measurements files are CSV files; Data Files use the same template.
         */
        Map<String, String> templateProperties = new HashMap<>();
        templateProperties.put(DeployedImplementationType.DATA_FILE.getDeployedImplementationType(), templateGUID);
        templateProperties.put(DeployedImplementationType.CSV_FILE.getDeployedImplementationType(), templateGUID);

        catalogTargetProperties.setTemplates(templateProperties);

        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(BasicFilesMonitoringConfigurationProperty.NEW_FILE_PROCESS_NAME.getName(), newFileProcessName);

        if (governanceContext.getRequestParameters() != null)
        {
            for (String requestParameter : governanceContext.getRequestParameters().keySet())
            {
                configurationProperties.put(requestParameter, governanceContext.getRequestParameters().get(requestParameter));
            }
        }

        catalogTargetProperties.setConfigurationProperties(configurationProperties);

        /*
         * A second catalog target for the same folder would have the connector process each new file twice.
         */
        if (this.getExistingRelationshipGUID(OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName, integrationConnectorGUID, folderGUID, null) == null)
        {
            governanceContext.getAssetClient().addCatalogTarget(integrationConnectorGUID,
                                                                folderGUID,
                                                                new MakeAnchorOptions(governanceContext.getAssetClient().getMetadataSourceOptions()),
                                                                catalogTargetProperties);
        }
    }


    /**
     * Create the landing area folder.
     *
     * @param pathName landing area folder name
     *
     * @throws InvalidParameterException the path name is null or empty
     */
    private void provisionLandingFolder(String pathName) throws InvalidParameterException
    {
        final String methodName = "provisionLandingFolder";
        final String parameterName1 = "pathName";

        propertyHelper.validateMandatoryName(pathName, parameterName1, methodName);

        File landingFolder = new File(pathName);

        if (! landingFolder.exists())
        {
            try
            {
                FileUtils.forceMkdir(landingFolder);
            }
            catch (IOException error)
            {
                logRecord(methodName,
                          GovernanceActionSamplesAuditCode.NO_LANDING_FOLDER.getMessageDefinition(governanceServiceName,
                                                                                                  pathName));
            }
        }
    }


    /**
     * Stat the watchdog process that waits for new files from the hospital
     * @param landingAreaFolderGUID unique identifier of the folder element
     * @param dataLakeTemplateName qualified name
     * @param newElementProcessName qualified name of the process to onboard the files into the landing area.
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException security error
     */
    private void initiateWatchdog(String landingAreaFolderGUID,
                                  String dataLakeTemplateName,
                                  String newElementProcessName) throws InvalidParameterException,
                                                                       PropertyServerException,
                                                                       UserNotAuthorizedException
    {
        final String actionTargetName = "watchedFolder";
        final String governanceActionTypeName = "EgeriaWatchdog::watch-for-new-files-in-folder";
        final String governanceEngineName = "ClinicalTrials@CocoPharmaceuticals";

        Map<String, String> requestParameters = governanceContext.getRequestParameters();

        if (requestParameters == null)
        {
            requestParameters = new HashMap<>();
        }
        requestParameters.put("interestingTypeName", OpenMetadataType.CSV_FILE.typeName);
        requestParameters.put("actionTargetName", "sourceFile");
        requestParameters.put("newElementProcessName", newElementProcessName);
        requestParameters.put("targetFileNamePattern", "DropFoot_{1, number,000000}.csv");
        requestParameters.put("publishZones", "data-lake,clinical-trials");
        requestParameters.put(MoveCopyFileRequestParameter.DESTINATION_TEMPLATE_NAME.getName(), dataLakeTemplateName);

        NewActionTarget newActionTarget = new NewActionTarget();
        newActionTarget.setActionTargetName(actionTargetName);
        newActionTarget.setActionTargetGUID(landingAreaFolderGUID);

        List<NewActionTarget> actionTargets = new ArrayList<>();

        actionTargets.add(newActionTarget);
        governanceContext.initiateGovernanceActionType(governanceActionTypeName,
                                                       null,
                                                       null,
                                                       actionTargets,
                                                       null,
                                                       requestParameters,
                                                       governanceServiceName,
                                                       governanceEngineName,
                                                       null);
    }

}
