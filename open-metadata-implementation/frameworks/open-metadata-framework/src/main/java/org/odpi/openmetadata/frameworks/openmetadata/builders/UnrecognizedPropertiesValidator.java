/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.builders;

import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFErrorCode;
import org.odpi.openmetadata.frameworks.openmetadata.search.BasicOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * UnrecognizedPropertiesValidator is used by the builders to detect that a properties bean was deserialized from
 * a request that included properties that the bean does not support.
 */
class UnrecognizedPropertiesValidator
{
    private static final String propertiesParameterName = "properties";


    /**
     * Throw an exception if the properties bean has captured unrecognized properties and the caller has not
     * turned off strict property validation.
     *
     * @param properties properties bean (may be null)
     * @param unrecognizedProperties the unrecognized properties captured by the bean (may be null)
     * @param options options from the caller - null means use the default, which is strict validation
     * @param builderClassName name of the calling builder
     * @param methodName calling method
     * @throws InvalidParameterException the bean includes unrecognized properties and strict validation is requested
     */
    static void validate(Object              properties,
                         Map<String, Object> unrecognizedProperties,
                         BasicOptions        options,
                         String              builderClassName,
                         String              methodName) throws InvalidParameterException
    {
        if ((unrecognizedProperties == null) || (unrecognizedProperties.isEmpty()))
        {
            return;
        }

        if ((options != null) && (! options.getStrictPropertyValidation()))
        {
            return;
        }

        List<String> propertyNames = new ArrayList<>(unrecognizedProperties.keySet());

        Collections.sort(propertyNames);

        throw new InvalidParameterException(OMFErrorCode.UNRECOGNIZED_PROPERTIES.getMessageDefinition(properties.getClass().getSimpleName(),
                                                                                                      propertyNames.toString()),
                                            builderClassName,
                                            methodName,
                                            propertiesParameterName);
    }
}
