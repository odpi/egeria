/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.opensurvey.measurements;

import java.util.Map;

/**
 * SurveyMetric describes the standard interface for an enum describing a list of metrics.
 */
public interface SurveyMetric
{
    /**
     * Return the property name used to store the measurement.
     *
     * @return name
     */
    String getPropertyName();


    /**
     * Return the data type of the property used to store the measure.
     *
     * @return data type name
     */
    String getDataType();


    /**
     * Return the name of the metric.
     *
     * @return string name
     */
    String getDisplayName();


    /**
     * Return the description of the metric.
     *
     * @return text
     */
    String getDescription();


    /**
     * Add the value of this metric to an annotation's resource properties.  A metric that could not be measured
     * is left out, so that it is not mistaken for a measurement of zero.
     *
     * @param resourceProperties resource properties to add the value to
     * @param value measured value (null if it could not be measured)
     */
    default void addValue(Map<String, String> resourceProperties,
                          Object              value)
    {
        if (value != null)
        {
            resourceProperties.put(this.getDisplayName(), value.toString());
        }
    }
}
