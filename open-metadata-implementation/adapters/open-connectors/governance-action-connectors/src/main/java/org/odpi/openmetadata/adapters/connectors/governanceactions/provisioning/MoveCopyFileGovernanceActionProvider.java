/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.provisioning;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;

import java.util.ArrayList;
import java.util.List;

/**
 * MoveCopyFileGovernanceActionProvider is the OCF connector provider for the Move or Copy File Provisioning Governance Action Service.
 * This is a Provisioning Governance Action Service.
 */
public class MoveCopyFileGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    static final String DEFAULT_TOP_LEVEL_PROCESS_NAME_PROPERTY = "Egeria:MoveCopyDeleteFileGovernanceActionService";

    static final String SOURCE_FILE_PROPERTY                    = "sourceFile";
    static final String SOURCE_FILE_PROPERTY_DESCRIPTION        = "The full path name of the source file.";
    static final String DESTINATION_FOLDER_PROPERTY             = "destinationFolder";
    static final String DESTINATION_FOLDER_PROPERTY_DESCRIPTION = "The full path name of the destination directory.";

    private static final String connectorClassName = MoveCopyFileGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public MoveCopyFileGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.MOVE_COPY_FILE,
              connectorClassName,
              null);

        supportedRequestTypes = MoveCopyFileRequestType.getRequestTypeTypes();

        supportedRequestParameters = MoveCopyFileRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();

        ActionTargetType actionTargetType = new ActionTargetType();

        actionTargetType.setName(SOURCE_FILE_PROPERTY);
        actionTargetType.setDescription(SOURCE_FILE_PROPERTY_DESCRIPTION);
        actionTargetType.setOpenMetadataTypeName(DeployedImplementationType.FILE.getAssociatedTypeName());
        actionTargetType.setDeployedImplementationType(DeployedImplementationType.FILE.getDeployedImplementationType());

        supportedActionTargetTypes.add(actionTargetType);

        actionTargetType = new ActionTargetType();

        actionTargetType.setName(DESTINATION_FOLDER_PROPERTY);
        actionTargetType.setDescription(DESTINATION_FOLDER_PROPERTY_DESCRIPTION);
        actionTargetType.setOpenMetadataTypeName(DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getAssociatedTypeName());
        actionTargetType.setDeployedImplementationType(DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getDeployedImplementationType());

        supportedActionTargetTypes.add(actionTargetType);

        producedActionTargetTypes = new ArrayList<>();
        super.producedActionTargetTypes.add(ActionTarget.NEW_ASSET.getActionTargetType());

        producedGuards = MoveCopyFileGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.TARGET_FILE_NAME_PATTERN.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.NO_LINEAGE.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.TOP_LEVEL_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.TOP_LEVEL_PROCESS_TEMPLATE_NAME.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.DESTINATION_TEMPLATE_NAME.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.DESTINATION_DIRECTORY.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.TOP_LEVEL_PROCESS_ONLY_LINEAGE.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.LINEAGE_FROM_SOURCE_FOLDER_ONLY.getName());
        recognizedConfigurationProperties.add(MoveCopyFileRequestParameter.LINEAGE_TO_DESTINATION_FOLDER_ONLY.getName());
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
