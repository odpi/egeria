/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.metadatasecurity.connectors.OpenMetadataServerSecurityProvider;

/**
 * OpenMetadataAccessSecurityProvider is the connector provider to the
 * sample security connector for the Coco Pharmaceuticals scenarios that uses an externalized secrets store to supply
 * user information.
 */
public class OpenMetadataAccessSecurityProvider extends OpenMetadataServerSecurityProvider
{
    /*
     * Class of the connector.
     */
    private static final String connectorClassName = "org.odpi.openmetadata.metadatasecurity.accessconnector.OpenMetadataAccessSecurityConnector";


    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * registry store implementation.
     */
    public OpenMetadataAccessSecurityProvider()
    {
        super(EgeriaOpenConnectorDefinition.OPEN_METADATA_ACCESS_SECURITY,
              connectorClassName,
              null);
    }
}
