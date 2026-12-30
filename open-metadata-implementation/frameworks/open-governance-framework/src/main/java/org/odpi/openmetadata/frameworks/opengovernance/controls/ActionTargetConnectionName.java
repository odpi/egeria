/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.opengovernance.controls;

import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;

import java.util.List;
import java.util.Map;

/**
 * ActionTargetConnectionName works out the name of the connection that a governance service should ask for when it
 * opens the connector to an asset.  The connectionName request parameter is used if it is set.  Otherwise, it is the
 * connectionName from the asset's action target.  The strictConnectionName request parameter says whether to use another
 * connection if the named one is not available.
 */
public class ActionTargetConnectionName
{
    /**
     * This class only has static methods.
     */
    private ActionTargetConnectionName()
    {
    }


    /**
     * Return the name of the connection to ask for.
     *
     * @param assetGUID unique identifier of the asset that the connector is for
     * @param requestParameters request parameters passed to the governance service (may be null)
     * @param actionTargetElements action targets passed to the governance service (may be null)
     * @return connection name, or null if no name has been requested
     */
    public static String getConnectionName(String                    assetGUID,
                                           Map<String, String>       requestParameters,
                                           List<ActionTargetElement> actionTargetElements)
    {
        if (requestParameters != null)
        {
            String requestedConnectionName = requestParameters.get(RequestParameter.CONNECTION_NAME.getName());

            if ((requestedConnectionName != null) && (! requestedConnectionName.isBlank()))
            {
                return requestedConnectionName;
            }
        }

        if ((assetGUID != null) && (actionTargetElements != null))
        {
            /*
             * The same asset may be passed as more than one action target, so keep looking until one of them
             * names a connection.
             */
            for (ActionTargetElement actionTargetElement : actionTargetElements)
            {
                if ((actionTargetElement != null) &&
                        (assetGUID.equals(actionTargetElement.getActionTargetGUID())) &&
                        (actionTargetElement.getConnectionName() != null) &&
                        (! actionTargetElement.getConnectionName().isBlank()))
                {
                    return actionTargetElement.getConnectionName();
                }
            }
        }

        return null;
    }


    /**
     * Return whether the caller asked for a failure, rather than a different connection, if the named connection is not
     * available.
     *
     * @param requestParameters request parameters passed to the governance service (may be null)
     * @return true if the strictConnectionName request parameter is set to true
     */
    public static boolean isStrictConnectionName(Map<String, String> requestParameters)
    {
        if (requestParameters != null)
        {
            String strictConnectionName = requestParameters.get(RequestParameter.STRICT_CONNECTION_NAME.getName());

            return (strictConnectionName != null) && (Boolean.parseBoolean(strictConnectionName.trim()));
        }

        return false;
    }
}
