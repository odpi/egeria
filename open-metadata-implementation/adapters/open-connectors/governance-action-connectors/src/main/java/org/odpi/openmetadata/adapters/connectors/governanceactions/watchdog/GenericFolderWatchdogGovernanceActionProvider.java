/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.watchdog;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.connectors.controls.SupportedTechnologyType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openwatchdog.controls.WatchdogRequestParameter;

import java.util.ArrayList;
import java.util.List;

/**
 * GenericFolderWatchdogGovernanceActionProvider is the OCF connector provider for the Generic Folder Watchdog Action Service.
 * This is a Watchdog Action Service.
 */
public class GenericFolderWatchdogGovernanceActionProvider extends GenericWatchdogGovernanceActionProvider
{

    /*
     * The folder to monitor can be passed as a GUID in the configuration properties or
     * request parameters.  Alternatively as an action target.
     */
    public static final String FOLDER_TARGET_PROPERTY = "watchedFolder";
    static final String FOLDER_TARGET_PROPERTY_DESCRIPTION = "This action target identifies the folder asset to watch.";

    private static final String connectorClassName = GenericFolderWatchdogGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public GenericFolderWatchdogGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.GENERIC_FOLDER_WATCHDOG,
              connectorClassName,
              null);

        supportedRequestTypes = GenericFolderRequestType.getRequestTypeTypes();

        supportedRequestParameters = WatchdogRequestParameter.getRequestParameterTypes();
        supportedRequestParameters.addAll(GenericFolderRequestParameter.getRequestParameterTypes());

        supportedActionTargetTypes = new ArrayList<>();
        ActionTargetType actionTargetType = new ActionTargetType();

        actionTargetType.setName(FOLDER_TARGET_PROPERTY);
        actionTargetType.setDescription(FOLDER_TARGET_PROPERTY_DESCRIPTION);
        actionTargetType.setOpenMetadataTypeName(DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getAssociatedTypeName());
        actionTargetType.setDeployedImplementationType(DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getDeployedImplementationType());

        super.supportedActionTargetTypes.add(actionTargetType);
        super.supportedTechnologyTypes = SupportedTechnologyType.getSupportedTechnologyTypes(new DeployedImplementationTypeDefinition[]{DeployedImplementationType.FILE_SYSTEM_DIRECTORY, DeployedImplementationType.DATA_FOLDER});

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        recognizedConfigurationProperties.add(GenericFolderRequestParameter.FOLDER_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.INTERESTING_TYPE_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.ACTION_TARGET_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.ACTION_TARGET_TWO_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.NEW_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.UPDATED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.DELETED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.CLASSIFIED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.RECLASSIFIED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.DECLASSIFIED_ELEMENT_PROCESS_NAME.getName());
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
