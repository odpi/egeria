/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.connectors;

import org.odpi.openmetadata.frameworks.connectors.OpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.connectors.OpenConnectorProviderBase;

import java.util.List;


/**
 * OpenMetadataServerSecurityProvider provides implementation of the connector provider for the
 * Open Metadata Server Security connector.
 */
public abstract class OpenMetadataServerSecurityProvider extends OpenConnectorProviderBase
{
    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * Security Connector implementation.
     */
    public OpenMetadataServerSecurityProvider()
    {
        Class<?>        connectorClass = OpenMetadataServerSecurityConnector.class;

        super.setConnectorClassName(connectorClass.getName());
    }


    /**
     * Constructor for an open connector provider.
     *
     * @param openConnectorDescription             connector definition
     * @param connectorClassName                   connector class name
     * @param recognizedConfigurationPropertyNames list of property names that the connector supports
     *                                             in the configuration properties.
     */
    public OpenMetadataServerSecurityProvider(OpenConnectorDefinition openConnectorDescription,
                                              String                  connectorClassName,
                                              List<String>            recognizedConfigurationPropertyNames)
    {
        super(openConnectorDescription, connectorClassName, recognizedConfigurationPropertyNames);
    }
}
