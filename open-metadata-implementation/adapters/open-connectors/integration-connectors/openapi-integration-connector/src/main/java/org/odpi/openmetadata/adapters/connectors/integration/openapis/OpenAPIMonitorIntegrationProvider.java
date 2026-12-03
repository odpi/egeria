/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.openapis;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.connectors.controls.SupportedTechnologyType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.integration.connectors.IntegrationConnectorProvider;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;

import java.util.List;


/**
 * OpenAPIMonitorIntegrationProvider is the base class provider for the openAPI integration connector.
 */
public class OpenAPIMonitorIntegrationProvider extends IntegrationConnectorProvider
{
    /*
     * Class of the connector.
     */
    private static final String connectorClassName      = "org.odpi.openmetadata.adapters.connectors.integration.openapis.OpenAPIMonitorIntegrationConnector";

    static final String TEMPLATE_QUALIFIED_NAME_CONFIGURATION_PROPERTY = "templateQualifiedName";

    /**
     * The path, added to an endpoint's URL, where its Open API specification is published.  As a configuration
     * property of the connector it sets the path for every endpoint.  As an additional property of an Endpoint
     * element it sets the path for that endpoint.
     */
    public static final String OPEN_API_SPEC_PATH_PROPERTY = "openAPISpecPath";

    /**
     * A comma-separated list of deployed implementation types.  When the connector is monitoring every catalogued
     * endpoint, it only monitors the endpoints of servers with one of these deployed implementation types.
     * It overrides the exclude list.
     */
    public static final String INCLUDE_DEPLOYED_IMPLEMENTATION_TYPES_PROPERTY = "includeDeployedImplementationTypes";

    /**
     * A comma-separated list of deployed implementation types.  When the connector is monitoring every catalogued
     * endpoint, it ignores the endpoints of servers with one of these deployed implementation types.
     */
    public static final String EXCLUDE_DEPLOYED_IMPLEMENTATION_TYPES_PROPERTY = "excludeDeployedImplementationTypes";

    /**
     * The path used when none is configured.  It is the default for services built with springdoc.
     */
    public static final String DEFAULT_OPEN_API_SPEC_PATH = "/v3/api-docs";


    /**
     * Constructor used to initialize the ConnectorProvider with the Java class name of the specific
     * store implementation.
     */
    public OpenAPIMonitorIntegrationProvider()
    {
        super(EgeriaOpenConnectorDefinition.OPEN_API_MONITORING_INTEGRATION_CONNECTOR,
              connectorClassName,
              List.of(TEMPLATE_QUALIFIED_NAME_CONFIGURATION_PROPERTY,
                      OPEN_API_SPEC_PATH_PROPERTY,
                      INCLUDE_DEPLOYED_IMPLEMENTATION_TYPES_PROPERTY,
                      EXCLUDE_DEPLOYED_IMPLEMENTATION_TYPES_PROPERTY));

        super.supportedTechnologyTypes = SupportedTechnologyType.getSupportedTechnologyTypes(new DeployedImplementationTypeDefinition[]{DeployedImplementationType.SOFTWARE_SERVER});
    }
}
