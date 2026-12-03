/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;

import java.util.Map;

/**
 * OpenLineageIdentity works out the OpenLineage identity that is recorded for a catalogued file, folder or
 * compound asset: the canonical path name in the resourceName property and the OpenLineage namespace in the
 * namespacePath property.  Lineage reported for that namespace and name is attached to the element, whichever
 * machine reports it.
 */
final class OpenLineageIdentity
{
    /**
     * Not instantiated.
     */
    private OpenLineageIdentity()
    {
    }


    /**
     * Return the OpenLineage namespace from the openLineageNamespace configuration property.  The default is
     * "file", which is the namespace for a file that is not tied to a host.
     *
     * @param configurationProperties configuration properties for the connector or catalog target
     * @return namespace
     */
    static String getOpenLineageNamespace(Map<String, Object> configurationProperties)
    {
        if (configurationProperties != null)
        {
            Object value = configurationProperties.get(BasicFilesMonitoringConfigurationProperty.OPEN_LINEAGE_NAMESPACE.getName());

            if ((value != null) && (! value.toString().isBlank()))
            {
                return value.toString().trim();
            }
        }

        return BasicFilesMonitoringConfigurationProperty.OPEN_LINEAGE_NAMESPACE.getExample();
    }


    /**
     * Does the catalogued element need its OpenLineage identity set?  The identity is the canonical path name
     * in the resourceName property and the OpenLineage namespace in the namespacePath property.
     *
     * @param properties properties of the catalogued element
     * @param canonicalPathName canonical path name of the file or directory
     * @param openLineageNamespace namespace to record
     * @return boolean
     */
    static boolean needsOpenLineageIdentity(AssetProperties properties,
                                            String          canonicalPathName,
                                            String          openLineageNamespace)
    {
        if ((properties == null) || (canonicalPathName == null) || (openLineageNamespace == null))
        {
            return false;
        }

        return (! canonicalPathName.equals(properties.getResourceName())) || (! openLineageNamespace.equals(properties.getNamespacePath()));
    }
}
